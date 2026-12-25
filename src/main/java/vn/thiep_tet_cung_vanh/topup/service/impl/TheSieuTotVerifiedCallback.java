package vn.thiep_tet_cung_vanh.topup.service.impl;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.util.DigestUtils;
import vn.thiep_tet_cung_vanh.topup.configuration.TheSieuTotProperties;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest.Carrier;
import vn.thiep_tet_cung_vanh.topup.entity.ScratchCardAttempt;
import vn.thiep_tet_cung_vanh.topup.entity.WalletTopUp;
import vn.thiep_tet_cung_vanh.topup.repository.ScratchCardAttemptRepository;
import vn.thiep_tet_cung_vanh.topup.repository.WalletTopUpRepository;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;
import vn.thiep_tet_cung_vanh.topup.service.TheSieuTotCallbackVerifier;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;

public class TheSieuTotVerifiedCallback implements TheSieuTotCallbackVerifier {
    private static final Pattern REFERENCE = Pattern.compile("TC[0-9A-F]{32}");
    private static final Pattern CARD_FIELD = Pattern.compile("[A-Za-z0-9]{6,32}");
    private static final Pattern SIGNATURE = Pattern.compile("[A-Fa-f0-9]{32}");

    private final TheSieuTotProperties properties;
    private final TheSieuTotPartnerGateway gateway;
    private final WalletTopUpRepository topUps;
    private final ScratchCardAttemptRepository cards;

    public TheSieuTotVerifiedCallback(TheSieuTotProperties properties, TheSieuTotPartnerGateway gateway,
                                      WalletTopUpRepository topUps, ScratchCardAttemptRepository cards) {
        this.properties = properties;
        this.gateway = gateway;
        this.topUps = topUps;
        this.cards = cards;
    }

    @Override
    public Optional<VerifiedResult> verify(HttpServletRequest request) {
        String reference = parameter(request, "request_id");
        String serial = parameter(request, "serial");
        String code = parameter(request, "code");
        String signature = parameter(request, "callback_sign");
        if (!REFERENCE.matcher(reference).matches() || !CARD_FIELD.matcher(serial).matches()
                || !CARD_FIELD.matcher(code).matches() || !validSignature(code, serial, signature)) {
            return Optional.empty();
        }
        var attempt = cards.findById(reference).orElse(null);
        if (attempt == null) return Optional.empty();

        String telco = parameter(request, "telco");
        var carrier = Arrays.stream(Carrier.values())
                .filter(candidate -> telco.isEmpty() || candidate.name().equals(telco))
                .filter(candidate -> attempt.fingerprint().equals(ScratchCardAttempt.fingerprint(candidate.name(), serial)))
                .findFirst().orElse(null);
        var topUp = topUps.findById(reference).orElse(null);
        if (carrier == null || topUp == null) return Optional.empty();
        if (!topUp.awaitingCardOutcome()) {
            return Optional.of(new VerifiedResult(reference, TheSieuTotPartnerGateway.PENDING));
        }

        // Trạng thái và mệnh giá dùng để cộng ví lấy từ lệnh check của đối tác.
        var outcome = gateway.check(reference, carrier, serial, code, topUp.amountVnd());
        if (outcome.status() == ScratchCardGateway.Status.PENDING && !"99".equals(parameter(request, "status"))) {
            throw new TopUpException(TopUpException.Kind.UNAVAILABLE, "Chưa xác nhận được kết quả từ Thẻ Siêu Tốt.");
        }
        return Optional.of(new VerifiedResult(reference, outcome));
    }

    private boolean validSignature(String code, String serial, String received) {
        if (!SIGNATURE.matcher(received).matches()) return false;
        String expected = DigestUtils.md5DigestAsHex((properties.partnerKey() + code + serial).getBytes(UTF_8));
        return MessageDigest.isEqual(expected.getBytes(UTF_8), received.toLowerCase(Locale.ROOT).getBytes(UTF_8));
    }

    private static String parameter(HttpServletRequest request, String key) {
        String[] values = request.getParameterValues(key);
        return values != null && values.length == 1 ? values[0] : "";
    }
}
