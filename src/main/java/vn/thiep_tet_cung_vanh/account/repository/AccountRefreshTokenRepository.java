package vn.thiep_tet_cung_vanh.account.repository;

import java.time.Instant;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.account.entity.AccountRefreshToken;

@Profile("!preview")
public interface AccountRefreshTokenRepository extends JpaRepository<AccountRefreshToken, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AccountRefreshToken> findByTokenHash(String tokenHash);

    boolean existsByIdAndExpiresAtAfter(String id, Instant now);

    @Modifying
    @Query("DELETE FROM AccountRefreshToken token WHERE token.tokenHash = :hash")
    void revokeByHash(@Param("hash") String hash);

    @Modifying
    @Query("DELETE FROM AccountRefreshToken token WHERE token.id = :id")
    void revokeById(@Param("id") String id);

    @Modifying
    @Query("DELETE FROM AccountRefreshToken token WHERE token.expiresAt <= :now")
    void deleteExpired(@Param("now") Instant now);
}
