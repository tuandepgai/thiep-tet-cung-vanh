package vn.thiep_tet_cung_vanh.checkout.repository;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.checkout.entity.CheckoutOrderItem;

@Profile("!preview")
public interface CheckoutOrderItemRepository extends JpaRepository<CheckoutOrderItem, Long> {
    List<CheckoutOrderItem> findByOrderIdOrderById(String orderId);

    @Query("SELECT COALESCE(MAX(item.drawRound), 1) FROM CheckoutOrderItem item WHERE item.username = :username AND item.packageCode = :code")
    int latestRound(@Param("username") String username, @Param("code") int code);

    @Query("SELECT item.sceneCode FROM CheckoutOrderItem item WHERE item.username = :username AND item.packageCode = :code AND item.drawRound = :round")
    List<String> scenesInRound(@Param("username") String username, @Param("code") int code, @Param("round") int round);
}
