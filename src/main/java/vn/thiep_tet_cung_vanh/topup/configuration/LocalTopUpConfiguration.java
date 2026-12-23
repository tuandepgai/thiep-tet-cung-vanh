package vn.thiep_tet_cung_vanh.topup.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/** Chỉ cho phép cộng số dư thử trên ứng dụng được cấu hình lắng nghe ở loopback. */
@Component
@EnableConfigurationProperties(SepayConfiguration.class)
public class LocalTopUpConfiguration {
    private final boolean enabled;

    LocalTopUpConfiguration(@Value("${app.wallet.local-topup:false}") boolean enabled,
                             @Value("${server.address:}") String bindAddress, SepayConfiguration sepay) {
        if ((enabled || sepay.enabled() && sepay.demo())
                && !"127.0.0.1".equals(bindAddress) && !"::1".equals(bindAddress)) {
            throw new IllegalStateException("Nạp tiền thử cần server.address là địa chỉ loopback.");
        }
        this.enabled = enabled;
    }

    public boolean enabled() {
        return enabled;
    }
}
