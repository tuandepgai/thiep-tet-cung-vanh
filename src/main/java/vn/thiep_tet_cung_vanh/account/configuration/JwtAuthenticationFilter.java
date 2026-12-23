package vn.thiep_tet_cung_vanh.account.configuration;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/** Xác thực các REST API bằng JWT từ header Bearer hoặc cookie của giao diện. */
class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtDecoder decoder;
    private final DefaultBearerTokenResolver bearerTokens = new DefaultBearerTokenResolver();

    JwtAuthenticationFilter(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            String token = bearerTokens.resolve(request);
            if (token == null) {
                var cookie = WebUtils.getCookie(request, AccountJwtCookies.NAME);
                token = cookie == null ? null : cookie.getValue();
            }
            if (token != null && !token.isBlank()) {
                var jwt = decoder.decode(token);
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER"))));
                SecurityContextHolder.setContext(context);
            }
        } catch (JwtException | OAuth2AuthenticationException ignored) {
            // JWT hết hạn hoặc bị thu hồi được xử lý như khách chưa đăng nhập.
            SecurityContextHolder.clearContext();
        }
        chain.doFilter(request, response);
    }
}
