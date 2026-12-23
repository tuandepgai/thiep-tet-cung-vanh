package vn.thiep_tet_cung_vanh.account.configuration;

import java.time.Duration;
import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;
import vn.thiep_tet_cung_vanh.account.service.AccountRefreshService.Credentials;

@Component
public class AccountJwtCookies {
    static final String NAME = "THIEP_TET_ACCESS";
    private static final String REFRESH_NAME = "THIEP_TET_REFRESH";
    private final CookieCsrfTokenRepository csrfTokens;

    AccountJwtCookies(CookieCsrfTokenRepository csrfTokens) {
        this.csrfTokens = csrfTokens;
    }

    public String readRefreshToken(HttpServletRequest request) {
        var cookie = WebUtils.getCookie(request, REFRESH_NAME);
        return cookie == null ? null : cookie.getValue();
    }

    public void write(Credentials credentials, HttpServletRequest request, HttpServletResponse response) {
        var now = Instant.now();
        var access = credentials.accessToken();
        setCookie(NAME, "/api", access.getTokenValue(),
                Duration.between(now, access.getExpiresAt()), request, response);
        setCookie(REFRESH_NAME, "/api/auth", credentials.refreshToken(),
                Duration.between(now, credentials.refreshExpiresAt()), request, response);
        csrfTokens.saveToken(null, request, response);
    }

    public void clear(HttpServletRequest request, HttpServletResponse response) {
        setCookie(NAME, "/api", "", Duration.ZERO, request, response);
        setCookie(REFRESH_NAME, "/api/auth", "", Duration.ZERO, request, response);
        csrfTokens.saveToken(null, request, response);
    }

    private void setCookie(String name, String path, String value, Duration maxAge,
                           HttpServletRequest request, HttpServletResponse response) {
        var cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .path(request.getContextPath() + path)
                .maxAge(Math.max(0, maxAge.toSeconds()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
