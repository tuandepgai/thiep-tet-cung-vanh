package vn.thiep_tet_cung_vanh.topup.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardTopUpService;
import vn.thiep_tet_cung_vanh.topup.service.TheSieuTotCallbackVerifier;

@ExtendWith(MockitoExtension.class)
class TheSieuTotWebhookControllerTests {
    @Mock ObjectProvider<TheSieuTotCallbackVerifier> verifiers;
    @Mock TheSieuTotCallbackVerifier verifier;
    @Mock ScratchCardTopUpService cards;

    @Test
    void refusesCallbackWhenThereIsNoVerifier() {
        var controller = new TheSieuTotWebhookController(verifiers, cards);
        var request = new MockHttpServletRequest("GET", TheSieuTotWebhookController.PATH);

        assertThat(controller.receive(request).getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        verifyNoInteractions(cards);
    }

    @Test
    void refusesCallbackThatFailsVerification() {
        var controller = new TheSieuTotWebhookController(verifiers, cards);
        var request = new MockHttpServletRequest("GET", TheSieuTotWebhookController.PATH);
        when(verifiers.getIfAvailable()).thenReturn(verifier);
        when(verifier.verify(request)).thenReturn(Optional.empty());

        assertThat(controller.receive(request).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(cards);
    }

    @Test
    void handsOnlyTheVerifiedResultToSettlement() {
        var controller = new TheSieuTotWebhookController(verifiers, cards);
        var request = new MockHttpServletRequest("GET", TheSieuTotWebhookController.PATH);
        var outcome = new ScratchCardGateway.Outcome(ScratchCardGateway.Status.ACCEPTED, 50_000);
        var result = new TheSieuTotCallbackVerifier.VerifiedResult("TC1234567890ABCDEF1234567890ABCDEF", outcome);
        when(verifiers.getIfAvailable()).thenReturn(verifier);
        when(verifier.verify(request)).thenReturn(Optional.of(result));

        var response = controller.receive(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "success");
        verify(cards).settle(result.reference(), outcome);
    }

    @Test
    void headRequestCannotTriggerSettlement() {
        var controller = new TheSieuTotWebhookController(verifiers, cards);
        var request = new MockHttpServletRequest("HEAD", TheSieuTotWebhookController.PATH);

        assertThat(controller.receive(request).getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        verifyNoInteractions(verifiers, cards);
    }
}
