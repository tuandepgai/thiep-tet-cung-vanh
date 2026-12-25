package vn.thiep_tet_cung_vanh.topup.service.impl;

import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpView;
import vn.thiep_tet_cung_vanh.topup.entity.ScratchCardAttempt;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardTopUpService;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;

@Service
@Profile("!preview")
class JpaScratchCardTopUpService implements ScratchCardTopUpService {
    private static final Set<Long> AMOUNTS = Set.of(20_000L, 50_000L, 100_000L, 200_000L);
    private static final Pattern CARD_FIELD = Pattern.compile("[A-Za-z0-9]{6,32}");

    private final ObjectProvider<ScratchCardGateway> gateways;
    private final ScratchCardTransactions transactions;

    JpaScratchCardTopUpService(ObjectProvider<ScratchCardGateway> gateways, ScratchCardTransactions transactions) {
        this.gateways = gateways;
        this.transactions = transactions;
    }

    @Override
    public boolean enabled() {
        return gateways.getIfAvailable() != null;
    }

    @Override
    public TopUpView submit(String username, ScratchCardRequest request) {
        var gateway = gateways.getIfAvailable();
        if (gateway == null) {
            throw new TopUpException(TopUpException.Kind.UNAVAILABLE, "Nạp bằng thẻ cào đang chờ kết nối đối tác.");
        }
        String serial = request.serial() == null ? "" : request.serial().trim();
        String pin = request.pin() == null ? "" : request.pin().trim();
        if (request.idempotencyKey() == null || request.carrier() == null || !AMOUNTS.contains(request.amountVnd())
                || !CARD_FIELD.matcher(serial).matches() || !CARD_FIELD.matcher(pin).matches()) {
            throw new TopUpException(TopUpException.Kind.INVALID_INPUT, "Kiểm tra nhà mạng, mệnh giá, số sê-ri và mã thẻ.");
        }

        var normalized = new ScratchCardRequest(request.idempotencyKey(), request.carrier(), request.amountVnd(), serial, pin);
        ScratchCardTransactions.Submission submission;
        try {
            submission = transactions.reserve(username, normalized, ScratchCardAttempt.fingerprint(normalized.carrier().name(), serial));
        } catch (DataIntegrityViolationException exception) {
            throw new TopUpException(TopUpException.Kind.CONFLICT, "Thẻ này đã được gửi để xử lý.");
        }
        var view = submission.view();
        if (!submission.created()) return view;

        var outcome = gateway.submit(view.reference(), normalized);
        return outcome.status() == ScratchCardGateway.Status.PENDING ? view : settle(view.reference(), outcome);
    }

    @Override
    public TopUpView settle(String reference, ScratchCardGateway.Outcome outcome) {
        return transactions.settle(reference, outcome);
    }

}
