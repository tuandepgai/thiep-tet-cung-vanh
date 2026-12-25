package vn.thiep_tet_cung_vanh.topup.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wallet_topups")
public class WalletTopUp {
    public enum Status { PENDING, CREDITED, REJECTED, WRONG_VALUE, MAINTENANCE }

    @Id
    private String reference;
    private String username;
    private String idempotencyKey;
    private long amountVnd;
    @Enumerated(EnumType.STRING)
    private Status status;
    private Long balanceAfterVnd;
    private Instant createdAt;
    private Instant creditedAt;

    protected WalletTopUp() {}

    public WalletTopUp(String reference, String username, String idempotencyKey, long amountVnd, Instant createdAt) {
        this.reference = reference;
        this.username = username;
        this.idempotencyKey = idempotencyKey;
        this.amountVnd = amountVnd;
        this.createdAt = createdAt;
        this.status = Status.PENDING;
    }

    public void markCredited(long balance, Instant now) {
        status = Status.CREDITED;
        balanceAfterVnd = balance;
        creditedAt = now;
    }

    public void markRejected() {
        status = Status.REJECTED;
    }

    public void markWrongValue() {
        status = Status.WRONG_VALUE;
    }

    public void markMaintenance() {
        status = Status.MAINTENANCE;
    }

    public boolean awaitingCardOutcome() {
        return status == Status.PENDING || status == Status.MAINTENANCE;
    }

    public String reference() { return reference; }
    public String username() { return username; }
    public long amountVnd() { return amountVnd; }
    public Status status() { return status; }
    public Long balanceAfterVnd() { return balanceAfterVnd; }
    public Instant createdAt() { return createdAt; }
    public Instant creditedAt() { return creditedAt; }
}
