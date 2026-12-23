package vn.thiep_tet_cung_vanh.checkout.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wallet_payments")
public class WalletPayment {
    @Id
    private String orderId;
    private String username;
    private long amountVnd;
    private long balanceAfterVnd;
    private Instant paidAt;

    protected WalletPayment() {}

    public WalletPayment(String orderId, String username, long amountVnd, long balanceAfterVnd, Instant paidAt) {
        this.orderId = orderId;
        this.username = username;
        this.amountVnd = amountVnd;
        this.balanceAfterVnd = balanceAfterVnd;
        this.paidAt = paidAt;
    }

    public long balanceAfterVnd() { return balanceAfterVnd; }
}
