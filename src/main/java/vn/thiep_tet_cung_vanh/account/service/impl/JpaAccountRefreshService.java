package vn.thiep_tet_cung_vanh.account.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.account.entity.AccountRefreshToken;
import vn.thiep_tet_cung_vanh.account.repository.AccountRefreshTokenRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountRefreshService;
import vn.thiep_tet_cung_vanh.account.service.AccountTokenService;

@Service
@Profile("!preview")
class JpaAccountRefreshService implements AccountRefreshService {
    private static final Duration LIFETIME = Duration.ofDays(7);
    private final SecureRandom random = new SecureRandom();
    private final AccountRefreshTokenRepository refreshTokens;
    private final AccountTokenService accessTokens;

    JpaAccountRefreshService(AccountRefreshTokenRepository refreshTokens, AccountTokenService accessTokens) {
        this.refreshTokens = refreshTokens;
        this.accessTokens = accessTokens;
    }

    @Override
    @Transactional
    public Credentials start(String username) {
        var now = Instant.now();
        String token = generate();
        var grant = refreshTokens.save(new AccountRefreshToken(UUID.randomUUID().toString(),
                hash(token), username, now.plus(LIFETIME)));
        return credentials(grant, token);
    }

    @Override
    @Transactional
    public Optional<Credentials> rotate(String refreshToken) {
        if (!hasToken(refreshToken)) {
            return Optional.empty();
        }
        // Khóa bản ghi đang dùng để hai yêu cầu đồng thời không thể cùng đổi một token.
        return refreshTokens.findByTokenHash(hash(refreshToken))
                .filter(grant -> grant.expiresAt().isAfter(Instant.now()))
                .map(grant -> {
                    String next = generate();
                    grant.rotateTo(hash(next));
                    return credentials(grant, next);
                });
    }

    @Override
    @Transactional
    public void revoke(String refreshToken, Jwt accessToken) {
        if (accessToken != null) {
            String grantId = accessToken.getClaimAsString(AccountTokenService.REFRESH_GRANT_CLAIM);
            if (grantId != null) {
                refreshTokens.revokeById(grantId);
            }
        }
        if (hasToken(refreshToken)) {
            refreshTokens.revokeByHash(hash(refreshToken));
        }
        refreshTokens.deleteExpired(Instant.now());
    }

    private Credentials credentials(AccountRefreshToken grant, String refreshToken) {
        return new Credentials(accessTokens.issue(grant.username(), grant.id()), refreshToken, grant.expiresAt());
    }

    private String generate() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean hasToken(String token) {
        return token != null && token.length() == 43;
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 unavailable", unavailable);
        }
    }
}
