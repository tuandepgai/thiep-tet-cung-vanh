package vn.thiep_tet_cung_vanh.account.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.account.configuration.AccountJwtCookies;
import vn.thiep_tet_cung_vanh.account.dto.AccountStatus;
import vn.thiep_tet_cung_vanh.account.dto.AccountView;
import vn.thiep_tet_cung_vanh.account.dto.LoginRequest;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;
import vn.thiep_tet_cung_vanh.account.service.AccountRefreshService;
import vn.thiep_tet_cung_vanh.account.service.AccountService;
import vn.thiep_tet_cung_vanh.account.service.AccountTokenService;
import vn.thiep_tet_cung_vanh.account.service.RegistrationException;

/** REST API cho hộp thoại Đăng ký / Đăng nhập và thanh tài khoản dùng chung trên web. */
@RestController
@Profile("!preview")
@RequestMapping("/api/auth")
class AccountApiController {
    private final AccountService accounts;
    private final AccountTokenService tokens;
    private final AccountRefreshService refreshTokens;
    private final AccountJwtCookies cookies;

    AccountApiController(AccountService accounts, AccountTokenService tokens, AccountRefreshService refreshTokens,
                         AccountJwtCookies cookies) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.cookies = cookies;
    }

    /** GET /api/auth/csrf cấp token trước khi giao diện gửi yêu cầu thay đổi trạng thái tài khoản. */
    @GetMapping("/csrf")
    ResponseEntity<CsrfToken> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(token);
    }

    /** GET /api/auth/me khôi phục tên hiển thị trên thanh tài khoản khi khách mở hoặc tải lại trang. */
    @GetMapping("/me")
    ResponseEntity<AccountStatus> currentAccount(@AuthenticationPrincipal Jwt token, HttpServletRequest request) {
        var account = token == null ? null : accounts.findAccount(token.getSubject()).orElse(null);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Refresh-Available", Boolean.toString(cookies.readRefreshToken(request) != null))
                .body(new AccountStatus(account));
    }

    /** POST /api/auth/register tạo tài khoản từ tab Đăng ký và cấp JWT cùng refresh token. */
    @PostMapping("/register")
    ResponseEntity<AccountView> register(@RequestBody RegistrationRequest input, @AuthenticationPrincipal Jwt previous,
                                         HttpServletRequest request, HttpServletResponse response) {
        var registered = accounts.register(input);
        issueToken(registered, previous, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(registered);
    }

    /** POST /api/auth/login xác thực thông tin từ tab Đăng nhập và cấp hai token cho khách. */
    @PostMapping("/login")
    ResponseEntity<AccountView> login(@RequestBody LoginRequest input, @AuthenticationPrincipal Jwt previous,
                                      HttpServletRequest request, HttpServletResponse response) {
        var loggedIn = accounts.login(input);
        issueToken(loggedIn, previous, request, response);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(loggedIn);
    }

    /** POST /api/auth/refresh giúp thanh tài khoản khôi phục đăng nhập khi JWT hết hạn. */
    @PostMapping("/refresh")
    ResponseEntity<AccountView> refresh(HttpServletRequest request, HttpServletResponse response) {
        var credentials = refreshTokens.rotate(cookies.readRefreshToken(request));
        if (credentials.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).build();
        }
        var next = credentials.get();
        var account = accounts.findAccount(next.accessToken().getSubject());
        if (account.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).build();
        }
        cookies.write(next, request, response);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(account.get());
    }

    /** POST /api/auth/logout phục vụ nút Đăng xuất, thu hồi cả JWT lẫn refresh token. */
    @PostMapping("/logout")
    ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt token, HttpServletRequest request,
                                HttpServletResponse response) {
        revokeCredentials(token, request);
        cookies.clear(request, response);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private void issueToken(AccountView account, Jwt previous, HttpServletRequest request, HttpServletResponse response) {
        revokeCredentials(previous, request);
        cookies.write(refreshTokens.start(account.username()), request, response);
    }

    private void revokeCredentials(Jwt token, HttpServletRequest request) {
        refreshTokens.revoke(cookies.readRefreshToken(request), token);
        if (token != null) {
            tokens.revoke(token);
        }
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail invalidCredentials() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Tên đăng nhập hoặc mật khẩu không đúng.");
    }

    @ExceptionHandler(RegistrationException.class)
    ProblemDetail invalidRegistration(RegistrationException exception) {
        var status = switch (exception.reason()) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case USERNAME_TAKEN -> HttpStatus.CONFLICT;
        };
        return ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    }
}
