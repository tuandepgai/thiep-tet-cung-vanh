package vn.thiep_tet_cung_vanh.checkout.repository;

import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.thiep_tet_cung_vanh.checkout.entity.CheckoutOrder;

@Profile("!preview")
public interface CheckoutOrderRepository extends JpaRepository<CheckoutOrder, String> {
    Optional<CheckoutOrder> findByUsernameAndIdempotencyKey(String username, String idempotencyKey);
}
