package vn.thiep_tet_cung_vanh.topup.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpView;
import vn.thiep_tet_cung_vanh.topup.entity.ScratchCardAttempt;
import vn.thiep_tet_cung_vanh.topup.entity.WalletTopUp;
import vn.thiep_tet_cung_vanh.topup.repository.ScratchCardAttemptRepository;
import vn.thiep_tet_cung_vanh.topup.repository.WalletTopUpRepository;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;

@Service
@Profile("!preview")
class ScratchCardTransactions {
    static final String PREFIX = "TC";

    record Submission(TopUpView view, boolean created) {}

    private final CustomerAccountRepository accounts;
    private final CustomerWalletRepository wallets;
    private final WalletTopUpRepository topUps;
    private final ScratchCardAttemptRepository cards;

    ScratchCardTransactions(CustomerAccountRepository accounts, CustomerWalletRepository wallets,
                            WalletTopUpRepository topUps, ScratchCardAttemptRepository cards) {
        this.accounts = accounts;
        this.wallets = wallets;
        this.topUps = topUps;
        this.cards = cards;
    }

    @Transactional
    public Submission reserve(String username, ScratchCardRequest request, String fingerprint) {
        lockAccount(username);
        String key = request.idempotencyKey().toString();
        var existing = topUps.findByUsernameAndIdempotencyKey(username, key);
        if (existing.isPresent()) {
            var topUp = existing.get();
            var sameCard = cards.findById(topUp.reference()).filter(card -> fingerprint.equals(card.fingerprint()));
            if (sameCard.isEmpty() || topUp.amountVnd() != request.amountVnd()) {
                throw new TopUpException(TopUpException.Kind.CONFLICT, "Mã yêu cầu đã dùng cho giao dịch khác.");
            }
            return new Submission(view(topUp), false);
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (topUps.countByUsernameAndReferenceStartingWithAndCreatedAtAfter(username, PREFIX,
                now.minus(Duration.ofMinutes(15))) >= 5) {
            throw new TopUpException(TopUpException.Kind.RATE_LIMITED, "Bạn đã gửi quá nhiều thẻ. Vui lòng thử lại sau ít phút.");
        }
        if (cards.existsByReservedFingerprint(fingerprint)) {
            throw new TopUpException(TopUpException.Kind.CONFLICT, "Thẻ này đã được gửi để xử lý.");
        }

        String reference = PREFIX + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        var topUp = topUps.saveAndFlush(new WalletTopUp(reference, username, key, request.amountVnd(), now));
        cards.saveAndFlush(new ScratchCardAttempt(reference, fingerprint));
        return new Submission(view(topUp), true);
    }

    @Transactional
    public TopUpView settle(String reference, ScratchCardGateway.Outcome outcome) {
        if (!reference.startsWith(PREFIX)) {
            throw new TopUpException(TopUpException.Kind.NOT_FOUND, "Không tìm thấy yêu cầu nạp thẻ.");
        }
        var topUp = topUps.lockByReference(reference)
                .orElseThrow(() -> new TopUpException(TopUpException.Kind.NOT_FOUND, "Không tìm thấy yêu cầu nạp thẻ."));
        if (!topUp.awaitingCardOutcome() || outcome.status() == ScratchCardGateway.Status.PENDING) {
            return view(topUp);
        }
        if (outcome.status() == ScratchCardGateway.Status.REJECTED) {
            topUp.markRejected();
            cards.findById(reference).orElseThrow().releaseForRetry();
        } else if (outcome.status() == ScratchCardGateway.Status.MAINTENANCE) {
            topUp.markMaintenance();
        } else if (outcome.status() == ScratchCardGateway.Status.WRONG_DENOMINATION
                || outcome.confirmedAmountVnd() != topUp.amountVnd()) {
            topUp.markWrongValue();
        } else {
            lockAccount(topUp.username());
            var wallet = wallets.findById(topUp.username())
                    .orElseThrow(() -> new TopUpException(TopUpException.Kind.CONFLICT, "Chưa có ví cho tài khoản này."));
            wallet.credit(topUp.amountVnd());
            topUp.markCredited(wallet.balanceVnd(), Instant.now().truncatedTo(ChronoUnit.MICROS));
        }
        return view(topUp);
    }

    private void lockAccount(String username) {
        accounts.lockForWalletUpdate(username)
                .orElseThrow(() -> new TopUpException(TopUpException.Kind.NOT_FOUND, "Không tìm thấy tài khoản."));
    }

    private static TopUpView view(WalletTopUp topUp) {
        return new TopUpView(topUp.reference(), topUp.amountVnd(), topUp.status().name(), topUp.balanceAfterVnd(),
                topUp.createdAt(), topUp.creditedAt(), "CARD", null);
    }
}
