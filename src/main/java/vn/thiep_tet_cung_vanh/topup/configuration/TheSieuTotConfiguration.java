package vn.thiep_tet_cung_vanh.topup.configuration;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import vn.thiep_tet_cung_vanh.topup.repository.ScratchCardAttemptRepository;
import vn.thiep_tet_cung_vanh.topup.repository.WalletTopUpRepository;
import vn.thiep_tet_cung_vanh.topup.service.TheSieuTotCallbackVerifier;
import vn.thiep_tet_cung_vanh.topup.service.impl.TheSieuTotPartnerGateway;
import vn.thiep_tet_cung_vanh.topup.service.impl.TheSieuTotVerifiedCallback;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(TheSieuTotProperties.class)
class TheSieuTotConfiguration {
    @Bean
    @Profile("!preview")
    @ConditionalOnProperty(prefix = "app.wallet.thesieutot", name = "enabled", havingValue = "true")
    TheSieuTotPartnerGateway theSieuTotGateway(TheSieuTotProperties properties) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var requests = new JdkClientHttpRequestFactory(http);
        requests.setReadTimeout(Duration.ofSeconds(8));
        return new TheSieuTotPartnerGateway(properties, RestClient.builder().requestFactory(requests).build());
    }

    @Bean
    @Profile("!preview")
    @ConditionalOnProperty(prefix = "app.wallet.thesieutot", name = "enabled", havingValue = "true")
    TheSieuTotCallbackVerifier theSieuTotCallback(TheSieuTotProperties properties,
                                               TheSieuTotPartnerGateway gateway,
                                               WalletTopUpRepository topUps, ScratchCardAttemptRepository cards) {
        return new TheSieuTotVerifiedCallback(properties, gateway, topUps, cards);
    }
}
