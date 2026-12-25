package vn.thiep_tet_cung_vanh.topup.configuration;

import java.net.URI;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Thông số kết nối dành cho bộ tích hợp đổi thẻ Thẻ Siêu Tốt. */
@ConfigurationProperties("app.wallet.thesieutot")
public record TheSieuTotProperties(boolean enabled, URI apiUrl, String partnerId, String partnerKey) {
    private static final URI CHARGING_URL = URI.create("https://thesieutot.com/chargingws/v2");

    public TheSieuTotProperties {
        if (apiUrl != null && apiUrl.toString().isEmpty()) {
            apiUrl = null;
        }
        if (apiUrl != null && (!"https".equalsIgnoreCase(apiUrl.getScheme()) || apiUrl.getHost() == null
                || apiUrl.getUserInfo() != null || apiUrl.getRawQuery() != null || apiUrl.getRawFragment() != null)) {
            throw new IllegalArgumentException("URL API Thẻ Siêu Tốt phải là URL HTTPS của đối tác.");
        }
        if (enabled && (!CHARGING_URL.equals(apiUrl) || partnerId == null || !partnerId.matches("[0-9]+")
                || partnerKey == null || partnerKey.isBlank()
                || partnerKey.chars().anyMatch(Character::isWhitespace))) {
            throw new IllegalArgumentException("Cần URL ChargingWS chính thức, Partner ID và Partner Key của Thẻ Siêu Tốt.");
        }
    }

    @Override
    public String toString() {
        return "TheSieuTotProperties[apiUrlConfigured=" + (apiUrl != null) + "]";
    }
}
