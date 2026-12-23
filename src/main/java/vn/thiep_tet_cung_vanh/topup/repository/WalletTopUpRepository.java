package vn.thiep_tet_cung_vanh.topup.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.topup.entity.WalletTopUp;

@Profile("!preview")
public interface WalletTopUpRepository extends JpaRepository<WalletTopUp, String> {
    Optional<WalletTopUp> findByUsernameAndIdempotencyKey(String username, String idempotencyKey);

    Optional<WalletTopUp> findByReferenceAndUsername(String reference, String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select topUp from WalletTopUp topUp where topUp.reference = :reference")
    Optional<WalletTopUp> lockByReference(@Param("reference") String reference);

    List<WalletTopUp> findTop30ByUsernameOrderByCreatedAtDescReferenceDesc(String username);
}
