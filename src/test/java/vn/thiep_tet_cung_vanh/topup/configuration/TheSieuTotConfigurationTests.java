package vn.thiep_tet_cung_vanh.topup.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import vn.thiep_tet_cung_vanh.topup.repository.ScratchCardAttemptRepository;
import vn.thiep_tet_cung_vanh.topup.repository.WalletTopUpRepository;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;
import vn.thiep_tet_cung_vanh.topup.service.TheSieuTotCallbackVerifier;

class TheSieuTotConfigurationTests {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(TheSieuTotConfiguration.class);

    @Test
    void acceptsMissingPartnerSettings() {
        context.withPropertyValues("THESIEUTOT_API_URL=", "THESIEUTOT_PARTNER_ID=", "THESIEUTOT_PARTNER_KEY=")
                .run(application -> {
                    assertThat(application.getBean(TheSieuTotProperties.class).apiUrl()).isNull();
                    assertThat(application).doesNotHaveBean(ScratchCardGateway.class);
                });
    }

    @Test
    void bindsPartnerSettingsWithoutExposingTheKey() {
        context.withPropertyValues(
                "THESIEUTOT_API_URL=https://provider.example/api",
                "THESIEUTOT_PARTNER_ID=000123",
                "THESIEUTOT_PARTNER_KEY=unit-test-placeholder")
                .run(application -> {
                    var settings = application.getBean(TheSieuTotProperties.class);
                    assertThat(settings.apiUrl()).isEqualTo(URI.create("https://provider.example/api"));
                    assertThat(settings.partnerId()).isEqualTo("000123");
                    assertThat(settings.partnerKey()).isEqualTo("unit-test-placeholder");
                    assertThat(settings.toString()).doesNotContain("unit-test-placeholder");
                    assertThat(application).doesNotHaveBean(ScratchCardGateway.class);
                });
    }

    @Test
    void rejectsAnInsecureApiUrl() {
        context.withPropertyValues("THESIEUTOT_API_URL=http://provider.example/api")
                .run(application -> assertThat(application).hasFailed());
    }

    @Test
    void registersGatewayAndVerifierOnlyWhenExplicitlyEnabled() {
        context.withBean(WalletTopUpRepository.class, () -> mock(WalletTopUpRepository.class))
                .withBean(ScratchCardAttemptRepository.class, () -> mock(ScratchCardAttemptRepository.class))
                .withPropertyValues("THESIEUTOT_ENABLED=true",
                        "THESIEUTOT_API_URL=https://thesieutot.com/chargingws/v2",
                        "THESIEUTOT_PARTNER_ID=000123", "THESIEUTOT_PARTNER_KEY=unit-test-placeholder")
                .run(application -> {
                    assertThat(application).hasSingleBean(ScratchCardGateway.class);
                    assertThat(application).hasSingleBean(TheSieuTotCallbackVerifier.class);
                });
    }
}
