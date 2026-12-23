package vn.thiep_tet_cung_vanh.topup.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import vn.thiep_tet_cung_vanh.topup.configuration.SepayConfiguration;
import vn.thiep_tet_cung_vanh.topup.dto.SepayTransfer;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;
import vn.thiep_tet_cung_vanh.topup.service.TopUpService;

/** REST API để SePay báo giao dịch tiền vào cho luồng Nạp tiền bằng QR. */
@RestController
@Profile("!preview")
public class SepayWebhookController {
    public static final String PATH = "/api/webhooks/sepay";

    private final SepayConfiguration sepay;
    private final TopUpService topUps;

    SepayWebhookController(SepayConfiguration sepay, TopUpService topUps) {
        this.sepay = sepay;
        this.topUps = topUps;
    }

    /** POST /api/webhooks/sepay xác thực khóa và cộng ví sau khi đối soát giao dịch. */
    @PostMapping(path = PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    Map<String, Boolean> receive(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
                                  @RequestBody SepayTransfer transfer) {
        if (!sepay.enabled()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        byte[] expected = ("Apikey " + sepay.webhookKey()).getBytes(StandardCharsets.UTF_8);
        if (auth == null || !MessageDigest.isEqual(expected, auth.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            topUps.acceptSepayTransfer(transfer);
        } catch (TopUpException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
        return Map.of("success", true);
    }
}
