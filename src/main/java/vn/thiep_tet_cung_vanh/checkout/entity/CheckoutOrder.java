package vn.thiep_tet_cung_vanh.checkout.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "checkout_orders")
public class CheckoutOrder {
    @Id
    private String id;
    private String username;
    private String idempotencyKey;
    private String requestHash;
    private long totalVnd;
    private String printName;
    @Lob
    private byte[] portrait;
    private boolean ageConfirmed;
    private boolean imageConsent;
    private boolean guardianConsent;
    private boolean publishConsent;
    private Instant createdAt;

    protected CheckoutOrder() {}

    public CheckoutOrder(String id, String username, String requestHash, long totalVnd, String printName,
                         byte[] portrait, String idempotencyKey, boolean publishConsent, Instant now) {
        this.id = id;
        this.username = username;
        this.requestHash = requestHash;
        this.totalVnd = totalVnd;
        this.printName = printName;
        this.portrait = portrait;
        this.idempotencyKey = idempotencyKey;
        this.ageConfirmed = true;
        this.imageConsent = true;
        this.guardianConsent = true;
        this.publishConsent = publishConsent;
        this.createdAt = now;
    }

    public String id() { return id; }
    public String requestHash() { return requestHash; }
    public long totalVnd() { return totalVnd; }
}
