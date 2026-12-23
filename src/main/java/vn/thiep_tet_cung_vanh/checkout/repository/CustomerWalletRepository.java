package vn.thiep_tet_cung_vanh.checkout.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.thiep_tet_cung_vanh.checkout.entity.CustomerWallet;

@Profile("!preview")
public interface CustomerWalletRepository extends JpaRepository<CustomerWallet, String> {

}
