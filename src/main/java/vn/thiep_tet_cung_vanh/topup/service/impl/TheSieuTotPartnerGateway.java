package vn.thiep_tet_cung_vanh.topup.service.impl;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.MediaType;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import vn.thiep_tet_cung_vanh.topup.configuration.TheSieuTotProperties;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;

/** Partner ChargingWS của Thẻ Siêu Tốt, gọi bằng HTTP đồng bộ. */
public class TheSieuTotPartnerGateway implements ScratchCardGateway {
    static final Outcome PENDING = new Outcome(Status.PENDING, 0);

    private static final Outcome REJECTED = new Outcome(Status.REJECTED, 0);
    private static final Outcome WRONG_DENOMINATION = new Outcome(Status.WRONG_DENOMINATION, 0);
    private static final Outcome MAINTENANCE = new Outcome(Status.MAINTENANCE, 0);
    private final TheSieuTotProperties properties;
    private final RestClient client;

    public TheSieuTotPartnerGateway(TheSieuTotProperties properties, RestClient client) {
        this.properties = properties;
        this.client = client;
    }

    @Override
    public Outcome submit(String reference, ScratchCardRequest request) {
        return send("charging", reference, request.carrier(), request.serial(), request.pin(), request.amountVnd());
    }

    Outcome check(String reference, ScratchCardRequest.Carrier carrier, String serial, String code, long amountVnd) {
        return send("check", reference, carrier, serial, code, amountVnd);
    }

    private Outcome send(String command, String reference, ScratchCardRequest.Carrier carrier,
                         String serial, String code, long amountVnd) {
        String telco = carrier.name();
        String signature = DigestUtils.md5DigestAsHex(
                (properties.partnerKey() + code + command + properties.partnerId() + reference + serial + telco)
                        .getBytes(UTF_8));
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("telco", telco);
        fields.put("code", code);
        fields.put("serial", serial);
        fields.put("amount", Long.toString(amountVnd));
        fields.put("request_id", reference);
        fields.put("partner_id", properties.partnerId());
        fields.put("sign", signature);
        fields.put("command", command);
        byte[] body = fields.entrySet().stream()
                .map(field -> field.getKey() + "=" + URLEncoder.encode(field.getValue(), UTF_8))
                .collect(Collectors.joining("&")).getBytes(UTF_8);
        ChargingResponse response;
        try {
            response = client.post().uri(properties.apiUrl())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(ChargingResponse.class);
        } catch (RestClientException exception) {
            // Giao dịch có thể đã đến đối tác. Chờ đối soát, không gửi lại thẻ.
            return PENDING;
        }
        if (response == null || !reference.equals(response.reference()) || response.status() == null
                || (response.telco() != null && !telco.equals(response.telco()))) {
            return PENDING;
        }
        return switch (response.status()) {
            case 1 -> validAmount(response, amountVnd);
            case 2 -> WRONG_DENOMINATION;
            case 3 -> REJECTED;
            case 4 -> MAINTENANCE;
            case 100, 102 -> "charging".equals(command) ? REJECTED : PENDING;
            default -> PENDING;
        };
    }

    private static Outcome validAmount(ChargingResponse response, long expectedAmountVnd) {
        if (response.declaredValue() == null || response.declaredValue() != expectedAmountVnd
                || response.value() == null || response.value() <= 0) {
            return PENDING;
        }
        return response.value() == expectedAmountVnd ? new Outcome(Status.ACCEPTED, response.value()) : WRONG_DENOMINATION;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ChargingResponse(Integer status, @JsonProperty("request_id") String reference, String telco,
                                    @JsonProperty("declared_value") Long declaredValue, Long value) {}
}
