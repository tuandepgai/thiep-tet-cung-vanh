package vn.thiep_tet_cung_vanh.checkout.repository;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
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

    @Query("""
            SELECT account.displayName AS displayName, COALESCE(scene.title, item.sceneCode) AS sceneTitle,
                   item.stars AS stars
            FROM CheckoutOrderItem item
            JOIN WalletPayment payment ON payment.orderId = item.orderId AND payment.username = item.username
            JOIN CustomerAccount account ON account.username = item.username
            LEFT JOIN CardSceneEntity scene ON scene.code = item.sceneCode
            ORDER BY payment.paidAt DESC, item.id DESC
            """)
    List<RecentPurchase> findRecentPurchases(Pageable limit);

    @Query("""
            SELECT account.displayName AS displayName, COUNT(item.id) AS cardCount
            FROM CheckoutOrderItem item
            JOIN WalletPayment payment ON payment.orderId = item.orderId AND payment.username = item.username
            JOIN CustomerAccount account ON account.username = item.username
            GROUP BY item.username, account.displayName
            ORDER BY COUNT(item.id) DESC, MIN(payment.paidAt), item.username
            """)
    List<BuyerRank> rankBuyers(Pageable limit);

    @Query("""
            SELECT DISTINCT item.packageCode AS packageCode, item.sceneCode AS sceneCode,
                   COALESCE(scene.title, item.sceneCode) AS sceneTitle, scene.category AS category
            FROM CheckoutOrderItem item
            JOIN WalletPayment payment ON payment.orderId = item.orderId AND payment.username = item.username
            LEFT JOIN CardSceneEntity scene ON scene.code = item.sceneCode
            WHERE item.username = :username AND item.packageCode IN (49, 99)
            """)
    List<CollectionScene> findPaidCollectionScenes(@Param("username") String username);

    interface RecentPurchase {
        String getDisplayName();
        String getSceneTitle();
        int getStars();
    }

    interface BuyerRank {
        String getDisplayName();
        long getCardCount();
    }

    interface CollectionScene {
        int getPackageCode();
        String getSceneCode();
        String getSceneTitle();
        String getCategory();
    }
}
