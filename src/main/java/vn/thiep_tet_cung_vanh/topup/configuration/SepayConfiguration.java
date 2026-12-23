package vn.thiep_tet_cung_vanh.topup.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.wallet.sepay")
public record SepayConfiguration(boolean enabled, boolean demo, String bankBin, String accountNumber,
                                 String accountName, String webhookKey) {
    public SepayConfiguration {
        if (enabled && (bankBin == null || !bankBin.matches("[0-9]{6}")
                || accountNumber == null || !accountNumber.matches("[0-9]{1,19}")
                || accountName == null || accountName.isBlank()
                || webhookKey == null || webhookKey.length() < 32 || webhookKey.chars().anyMatch(Character::isWhitespace))) {
            throw new IllegalStateException("Nạp QR cần BIN ngân hàng, tài khoản nhận, tên chủ tài khoản và khóa webhook tối thiểu 32 ký tự.");
        }
    }
}
