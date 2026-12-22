package vn.thiep_tet_cung_vanh.account.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.thiep_tet_cung_vanh.account.entity.CustomerAccount;

@Profile("!preview")
public interface CustomerAccountRepository extends JpaRepository<CustomerAccount, String> {}
