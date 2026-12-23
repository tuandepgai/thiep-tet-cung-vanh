package vn.thiep_tet_cung_vanh.account.repository;

import java.time.Instant;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.account.entity.RevokedAccountToken;

@Profile("!preview")
public interface RevokedAccountTokenRepository extends JpaRepository<RevokedAccountToken, String> {
    @Modifying
    @Query(value = """
            INSERT INTO revoked_account_tokens (token_id, expires_at)
            VALUES (:tokenId, :expiresAt)
            ON DUPLICATE KEY UPDATE token_id = revoked_account_tokens.token_id
            """, nativeQuery = true)
    void revoke(@Param("tokenId") String tokenId, @Param("expiresAt") Instant expiresAt);

    @Modifying
    @Query("DELETE FROM RevokedAccountToken token WHERE token.expiresAt < :cutoff")
    void deleteExpired(@Param("cutoff") Instant cutoff);
}
