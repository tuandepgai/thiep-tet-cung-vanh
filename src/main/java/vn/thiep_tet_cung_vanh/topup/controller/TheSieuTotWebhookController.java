package vn.thiep_tet_cung_vanh.topup.controller;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardTopUpService;
import vn.thiep_tet_cung_vanh.topup.service.TheSieuTotCallbackVerifier;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;

/** Callback của Thẻ Siêu Tốt để cập nhật trạng thái nạp thẻ và cộng ví khi xác nhận hợp lệ. */
@RestController
@Profile("!preview")
public class TheSieuTotWebhookController {
    public static final String PATH = "/api/webhooks/thesieutot";

    private final ObjectProvider<TheSieuTotCallbackVerifier> verifiers;
    private final ScratchCardTopUpService cards;

    TheSieuTotWebhookController(ObjectProvider<TheSieuTotCallbackVerifier> verifiers, ScratchCardTopUpService cards) {
        this.verifiers = verifiers;
        this.cards = cards;
    }

    @GetMapping(PATH)
    ResponseEntity<Map<String, String>> receive(HttpServletRequest request) {
        if (!"GET".equals(request.getMethod())) {
            return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).build();
        }
        var verifier = verifiers.getIfAvailable();
        if (verifier == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        try {
            var result = verifier.verify(request).orElse(null);
            if (result == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            cards.settle(result.reference(), result.outcome());
            return ResponseEntity.ok(Map.of("status", "success"));
        } catch (TopUpException exception) {
            var status = switch (exception.kind()) {
                case NOT_FOUND -> HttpStatus.NOT_FOUND;
                case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
                default -> HttpStatus.CONFLICT;
            };
            return ResponseEntity.status(status).build();
        }
    }
}
