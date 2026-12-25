package vn.thiep_tet_cung_vanh.topup.service.impl;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestClient;
import vn.thiep_tet_cung_vanh.topup.configuration.TheSieuTotProperties;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest.Carrier;
import vn.thiep_tet_cung_vanh.topup.entity.ScratchCardAttempt;
import vn.thiep_tet_cung_vanh.topup.entity.WalletTopUp;
import vn.thiep_tet_cung_vanh.topup.repository.ScratchCardAttemptRepository;
import vn.thiep_tet_cung_vanh.topup.repository.WalletTopUpRepository;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway.Status;

class TheSieuTotPartnerTests {
    private static final String REFERENCE = "TC1234567890ABCDEF1234567890ABCDEF";
    private static final String CODE = "UNITTEST123456";
    private static final String SERIAL = "UNITTEST987654";
    private static final TheSieuTotProperties SETTINGS = new TheSieuTotProperties(true,
            URI.create("https://thesieutot.com/chargingws/v2"), "123456", "test-placeholder-secret");

    private final RestClient.Builder requests = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(requests).build();
    private final TheSieuTotPartnerGateway gateway = new TheSieuTotPartnerGateway(SETTINGS, requests.build());
    private final WalletTopUpRepository topUps = mock(WalletTopUpRepository.class);
    private final ScratchCardAttemptRepository cards = mock(ScratchCardAttemptRepository.class);

    @Test
    void submissionSignsTheFormAndUsesFaceValueBeforeFees() {
        String signature = DigestUtils.md5DigestAsHex((SETTINGS.partnerKey() + CODE + "charging"
                + SETTINGS.partnerId() + REFERENCE + SERIAL + "VIETTEL").getBytes(UTF_8));
        server.expect(requestTo(SETTINGS.apiUrl())).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().string(containsString("command=charging")))
                .andExpect(content().string(containsString("sign=" + signature)))
                .andRespond(withSuccess("""
                        {"request_id":"%s","status":1,"declared_value":50000,"value":50000,"amount":47500}
                        """.formatted(REFERENCE), MediaType.APPLICATION_JSON));

        var result = gateway.submit(REFERENCE, new ScratchCardRequest(UUID.randomUUID(), Carrier.VIETTEL, 50_000, SERIAL, CODE));

        assertThat(result.status()).isEqualTo(Status.ACCEPTED);
        assertThat(result.confirmedAmountVnd()).isEqualTo(50_000);
        server.verify();
    }

    @ParameterizedTest
    @CsvSource({"2, WRONG_DENOMINATION", "3, REJECTED", "4, MAINTENANCE", "99, PENDING"})
    void retainsDistinctPartnerOutcomes(int status, Status expected) {
        server.expect(requestTo(SETTINGS.apiUrl())).andRespond(withSuccess(
                """
                {"request_id":"%s","status":%d}
                """.formatted(REFERENCE, status), MediaType.APPLICATION_JSON));

        var request = new ScratchCardRequest(UUID.randomUUID(), Carrier.VIETTEL, 50_000, SERIAL, CODE);
        assertThat(gateway.submit(REFERENCE, request).status()).isEqualTo(expected);
        server.verify();
    }

    @Test
    void callbackUsesTheCheckedStatusAndIgnoresCallbackAmount() {
        var attempt = new ScratchCardAttempt(REFERENCE, ScratchCardAttempt.fingerprint("VIETTEL", SERIAL));
        when(cards.findById(REFERENCE)).thenReturn(Optional.of(attempt));
        when(topUps.findById(REFERENCE)).thenReturn(Optional.of(
                new WalletTopUp(REFERENCE, "customer", UUID.randomUUID().toString(), 50_000, Instant.now())));
        server.expect(requestTo(SETTINGS.apiUrl())).andExpect(content().string(containsString("command=check")))
                .andExpect(content().string(containsString("amount=50000")))
                .andRespond(withSuccess("""
                        {"request_id":"%s","status":2,"declared_value":50000,"value":20000}
                        """.formatted(REFERENCE), MediaType.APPLICATION_JSON));
        var request = callback(DigestUtils.md5DigestAsHex((SETTINGS.partnerKey() + CODE + SERIAL).getBytes(UTF_8)));
        request.addParameter("value", "999999");

        var result = new TheSieuTotVerifiedCallback(SETTINGS, gateway, topUps, cards).verify(request).orElseThrow();

        assertThat(result.reference()).isEqualTo(REFERENCE);
        assertThat(result.outcome().status()).isEqualTo(Status.WRONG_DENOMINATION);
        server.verify();
    }

    @Test
    void invalidCallbackSignatureNeverQueriesPartnerOrDatabase() {
        var request = callback("0".repeat(32));

        assertThat(new TheSieuTotVerifiedCallback(SETTINGS, gateway, topUps, cards).verify(request)).isEmpty();
        verifyNoInteractions(topUps, cards);
        server.verify();
    }

    private static MockHttpServletRequest callback(String signature) {
        var request = new MockHttpServletRequest("GET", "/api/webhooks/thesieutot");
        request.addParameter("request_id", REFERENCE);
        request.addParameter("status", "1");
        request.addParameter("code", CODE);
        request.addParameter("serial", SERIAL);
        request.addParameter("callback_sign", signature);
        return request;
    }
}
