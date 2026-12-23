package vn.thiep_tet_cung_vanh.account.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.account.entity.CustomerAccount;

@Profile("!preview")
public interface CustomerAccountRepository extends JpaRepository<CustomerAccount, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT account FROM CustomerAccount account WHERE account.username = :username")
    Optional<CustomerAccount> lockForWalletUpdate(@Param("username") String username);
}
