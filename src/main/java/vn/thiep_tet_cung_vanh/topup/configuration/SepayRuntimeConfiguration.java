package vn.thiep_tet_cung_vanh.topup.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Chỉ cho phép chạy SePay sandbox trên ứng dụng lắng nghe ở loopback. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SepayConfiguration.class)
class SepayRuntimeConfiguration {
    SepayRuntimeConfiguration(@Value("${server.address:}") String bindAddress, SepayConfiguration sepay) {
        if (sepay.enabled() && sepay.demo()
                && !"127.0.0.1".equals(bindAddress) && !"::1".equals(bindAddress)) {
            throw new IllegalStateException("SePay sandbox cần server.address là địa chỉ loopback.");
        }
    }
}
