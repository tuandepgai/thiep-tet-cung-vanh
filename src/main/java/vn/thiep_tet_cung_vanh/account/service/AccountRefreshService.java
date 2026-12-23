package vn.thiep_tet_cung_vanh.account.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.security.oauth2.jwt.Jwt;

public interface AccountRefreshService {
    Credentials start(String username);

    Optional<Credentials> rotate(String refreshToken);

    void revoke(String refreshToken, Jwt accessToken);

    record Credentials(Jwt accessToken, String refreshToken, Instant refreshExpiresAt) {}
}
