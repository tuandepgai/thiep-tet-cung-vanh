package vn.thiep_tet_cung_vanh.checkout.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Table;

@Entity
@Table(name = "checkout_order_items")
public class CheckoutOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String orderId;
    private String username;
    private int packageCode;
    private String sceneCode;
    private int priceVnd;
    private int stars;
    private int drawRound;

    protected CheckoutOrderItem() {}

    public CheckoutOrderItem(String orderId, String username, int packageCode, String sceneCode,
                             int priceVnd, int stars, int drawRound) {
        this.orderId = orderId;
        this.username = username;
        this.packageCode = packageCode;
        this.sceneCode = sceneCode;
        this.priceVnd = priceVnd;
        this.stars = stars;
        this.drawRound = drawRound;
    }

    public int packageCode() { return packageCode; }
    public String sceneCode() { return sceneCode; }
    public int stars() { return stars; }
}
