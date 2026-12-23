package vn.thiep_tet_cung_vanh.account.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.account.configuration.AccountJwtConfiguration;
import vn.thiep_tet_cung_vanh.account.repository.RevokedAccountTokenRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountTokenService;

@Service
@Profile("!preview")
class JwtAccountTokenService implements AccountTokenService {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);
    private final JwtEncoder encoder;
    private final RevokedAccountTokenRepository revokedTokens;

    JwtAccountTokenService(JwtEncoder encoder, RevokedAccountTokenRepository revokedTokens) {
        this.encoder = encoder;
        this.revokedTokens = revokedTokens;
    }

    @Override
    public Jwt issue(String username, String refreshGrantId) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(AccountJwtConfiguration.ISSUER)
                .subject(username)
                .claim(REFRESH_GRANT_CLAIM, refreshGrantId)
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_LIFETIME))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(AccountJwtConfiguration.ALGORITHM).build(), claims));
    }

    @Override
    @Transactional
    public void revoke(Jwt token) {
        revokedTokens.revoke(token.getId(), token.getExpiresAt());
        // Giữ bản ghi trong khoảng dung sai 60 giây của bộ kiểm tra thời hạn JWT.
        revokedTokens.deleteExpired(Instant.now().minusSeconds(60));
    }
}
