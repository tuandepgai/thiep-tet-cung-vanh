package vn.thiep_tet_cung_vanh.account.entity;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "revoked_account_tokens")
public class RevokedAccountToken {
    @Id
    private String tokenId;
    private Instant expiresAt;

    protected RevokedAccountToken() {}
}
