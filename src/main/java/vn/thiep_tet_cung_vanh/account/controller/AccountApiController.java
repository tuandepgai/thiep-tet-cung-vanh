package vn.thiep_tet_cung_vanh.account.controller;

import java.security.Principal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.account.configuration.AccountSession;
import vn.thiep_tet_cung_vanh.account.dto.AccountView;
import vn.thiep_tet_cung_vanh.account.dto.LoginRequest;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;
import vn.thiep_tet_cung_vanh.account.dto.SessionView;
import vn.thiep_tet_cung_vanh.account.service.AccountService;
import vn.thiep_tet_cung_vanh.account.service.RegistrationException;

/** REST API cho hộp thoại Đăng ký / Đăng nhập và thanh tài khoản dùng chung trên web. */
@RestController
@Profile("!preview")
@RequestMapping("/api/auth")
class AccountApiController {
    private final AccountService accounts;
    private final AccountSession accountSession;

    AccountApiController(AccountService accounts, AccountSession accountSession) {
        this.accounts = accounts;
        this.accountSession = accountSession;
    }

    /** GET /api/auth/csrf cấp token trước khi giao diện gửi đăng ký, đăng nhập hoặc đăng xuất. */
    @GetMapping("/csrf")
    ResponseEntity<CsrfToken> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(token);
    }

    /** GET /api/auth/me khôi phục tên hiển thị trên thanh tài khoản khi khách mở hoặc tải lại trang. */
    @GetMapping("/me")
    ResponseEntity<SessionView> session(Principal principal) {
        var account = principal == null ? null : accounts.findAccount(principal.getName()).orElse(null);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new SessionView(account));
    }

    /** POST /api/auth/register tạo tài khoản từ tab Đăng ký và mở phiên đăng nhập. */
    @PostMapping("/register")
    ResponseEntity<AccountView> register(@RequestBody RegistrationRequest input, HttpServletRequest request,
                                         HttpServletResponse response) {
        var registered = accounts.register(input);
        accountSession.establish(registered.authentication(), request, response);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(registered.account());
    }

    /** POST /api/auth/login xác thực thông tin từ tab Đăng nhập và mở phiên cho khách. */
    @PostMapping("/login")
    ResponseEntity<AccountView> login(@RequestBody LoginRequest input, HttpServletRequest request,
                                      HttpServletResponse response) {
        var loggedIn = accounts.login(input);
        accountSession.establish(loggedIn.authentication(), request, response);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(loggedIn.account());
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
