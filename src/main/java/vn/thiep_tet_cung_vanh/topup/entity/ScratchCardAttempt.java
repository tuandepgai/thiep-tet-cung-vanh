package vn.thiep_tet_cung_vanh.topup.entity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wallet_scratch_card_attempts")
public class ScratchCardAttempt {
    @Id
    private String reference;
    private String fingerprint;
    private String reservedFingerprint;

    protected ScratchCardAttempt() {}

    public ScratchCardAttempt(String reference, String fingerprint) {
        this.reference = reference;
        this.fingerprint = fingerprint;
        this.reservedFingerprint = fingerprint;
    }

    public String fingerprint() { return fingerprint; }

    public void releaseForRetry() { reservedFingerprint = null; }

    public static String fingerprint(String carrier, String serial) {
        String identifier = carrier + ":" + serial.toUpperCase(Locale.ROOT);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(identifier.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
