package vn.thiep_tet_cung_vanh.account.service;

import org.springframework.security.oauth2.jwt.Jwt;

public interface AccountTokenService {
    String REFRESH_GRANT_CLAIM = "grant_id";

    Jwt issue(String username, String refreshGrantId);

    void revoke(Jwt token);
}
