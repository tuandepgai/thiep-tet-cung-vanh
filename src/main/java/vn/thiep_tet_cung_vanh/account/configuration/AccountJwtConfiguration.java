package vn.thiep_tet_cung_vanh.account.configuration;

import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.thiep_tet_cung_vanh.account.repository.RevokedAccountTokenRepository;
import vn.thiep_tet_cung_vanh.account.repository.AccountRefreshTokenRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountTokenService;

@Configuration(proxyBeanMethods = false)
@Profile("!preview")
public class AccountJwtConfiguration {
    public static final String ISSUER = "thiep-tet-cung-vanh";
    public static final MacAlgorithm ALGORITHM = MacAlgorithm.HS256;

    @Bean
    SecretKey accountJwtKey(@Value("${app.auth.jwt.secret}") String configuredSecret) throws NoSuchAlgorithmException {
        if (configuredSecret.isBlank()) {
            var generator = KeyGenerator.getInstance("HmacSHA256");
            generator.init(256);
            return generator.generateKey();
        }

        byte[] bytes = Base64.getDecoder().decode(configuredSecret.strip());
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET phải là khóa Base64 có ít nhất 32 byte sau khi giải mã.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder accountJwtEncoder(SecretKey key) {
        return NimbusJwtEncoder.withSecretKey(key).algorithm(ALGORITHM).build();
    }

    @Bean
    JwtDecoder accountJwtDecoder(SecretKey key, RevokedAccountTokenRepository revokedTokens,
                                AccountRefreshTokenRepository refreshTokens) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(ALGORITHM).build();
        var standard = JwtValidators.createDefaultWithIssuer(ISSUER);
        decoder.setJwtValidator(token -> {
            var result = standard.validate(token);
            if (result.hasErrors()) {
                return result;
            }
            String tokenId = token.getId();
            if (token.getSubject() == null || token.getSubject().isBlank() || token.getExpiresAt() == null
                    || tokenId == null || tokenId.isBlank() || revokedTokens.existsById(tokenId)) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            }
            String grantId = token.getClaimAsString(AccountTokenService.REFRESH_GRANT_CLAIM);
            if (grantId != null && !refreshTokens.existsByIdAndExpiresAtAfter(grantId, Instant.now())) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
            }
            return OAuth2TokenValidatorResult.success();
        });
        return decoder;
    }
}
