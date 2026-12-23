package vn.thiep_tet_cung_vanh.account.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "account_refresh_tokens")
public class AccountRefreshToken {
    @Id
    private String id;
    private String tokenHash;
    private String username;
    private Instant expiresAt;

    protected AccountRefreshToken() {}

    public AccountRefreshToken(String id, String tokenHash, String username, Instant expiresAt) {
        this.id = id;
        this.tokenHash = tokenHash;
        this.username = username;
        this.expiresAt = expiresAt;
    }

    public String id() {
        return id;
    }

    public String username() {
        return username;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public void rotateTo(String newHash) {
        tokenHash = newHash;
    }
}
