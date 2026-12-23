package vn.thiep_tet_cung_vanh.topup.service.impl;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.checkout.entity.CustomerWallet;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;
import vn.thiep_tet_cung_vanh.topup.configuration.LocalTopUpConfiguration;
import vn.thiep_tet_cung_vanh.topup.configuration.SepayConfiguration;
import vn.thiep_tet_cung_vanh.topup.dto.SepayTransfer;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpPage;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpQr;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpView;
import vn.thiep_tet_cung_vanh.topup.entity.WalletTopUp;
import vn.thiep_tet_cung_vanh.topup.entity.SepayReceipt;
import vn.thiep_tet_cung_vanh.topup.repository.WalletTopUpRepository;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;
import vn.thiep_tet_cung_vanh.topup.service.TopUpService;

@Service
@Profile("!preview")
class JpaTopUpService implements TopUpService {
    private static final Pattern QR_REFERENCE = Pattern.compile("(?<![A-Z0-9])TTV[0-9A-F]{16}(?![A-Z0-9])");

    private final CustomerAccountRepository accounts;
    private final CustomerWalletRepository wallets;
    private final WalletTopUpRepository topUps;
    private final LocalTopUpConfiguration local;
    private final SepayConfiguration sepay;
    private final EntityManager entities;

    JpaTopUpService(CustomerAccountRepository accounts, CustomerWalletRepository wallets,
                    WalletTopUpRepository topUps, LocalTopUpConfiguration local,
                    SepayConfiguration sepay, EntityManager entities) {
        this.accounts = accounts;
        this.wallets = wallets;
        this.topUps = topUps;
        this.local = local;
        this.sepay = sepay;
        this.entities = entities;
    }

    @Override
    @Transactional(readOnly = true)
    public TopUpPage load(String username) {
        long balance = wallets.findById(username).map(CustomerWallet::balanceVnd).orElse(0L);
        var history = topUps.findTop30ByUsernameOrderByCreatedAtDescReferenceDesc(username);
        return new TopUpPage(balance, local.enabled(), sepay.enabled(), sepay.demo(),
                history.stream().map(this::view).toList());
    }

    @Override
    @Transactional
    public TopUpView openLocalTopUp(String username, TopUpRequest request) {
        requireLocalMode();
        return open(username, request, false);
    }

    @Override
    @Transactional
    public TopUpView openQrTopUp(String username, TopUpRequest request) {
        if (!sepay.enabled()) {
            throw new TopUpException(TopUpException.Kind.UNAVAILABLE, "Chuyển khoản QR chưa khả dụng.");
        }
        return open(username, request, true);
    }

    private TopUpView open(String username, TopUpRequest request, boolean qr) {
        if (request.idempotencyKey() == null || request.amountVnd() < 10_000L || request.amountVnd() > 1_000_000L) {
            throw new TopUpException(TopUpException.Kind.INVALID_INPUT, "Cần mã yêu cầu và số tiền nạp từ 10.000đ đến 1.000.000đ.");
        }
        lockAccount(username);
        var key = request.idempotencyKey().toString();
        var existing = topUps.findByUsernameAndIdempotencyKey(username, key);
        if (existing.isPresent()) {
            var topUp = existing.get();
            if (topUp.amountVnd() != request.amountVnd() || isQr(topUp.reference()) != qr) {
                throw new TopUpException(TopUpException.Kind.CONFLICT, "Mã yêu cầu đã dùng cho giao dịch khác.");
            }
            return view(topUp);
        }
        String random = UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        String reference = qr ? "TTV" + random.substring(16) : "TT" + random;
        return view(topUps.save(new WalletTopUp(reference, username, key, request.amountVnd(), now())));
    }

    @Override
    @Transactional
    public TopUpView confirmLocalTopUp(String username, String reference) {
        requireLocalMode();
        if (isQr(reference)) {
            throw new TopUpException(TopUpException.Kind.NOT_FOUND, "Không tìm thấy giao dịch nạp thử.");
        }
        // Dùng chung khóa tài khoản với thanh toán để nạp và trừ ví không ghi đè số dư lẫn nhau.
        lockAccount(username);
        var topUp = topUps.findByReferenceAndUsername(reference, username)
                .orElseThrow(() -> new TopUpException(TopUpException.Kind.NOT_FOUND, "Không tìm thấy giao dịch nạp."));
        if (topUp.status() == WalletTopUp.Status.PENDING) {
            credit(topUp);
        }
        return view(topUp);
    }

    @Override
    @Transactional
    public void acceptSepayTransfer(SepayTransfer transfer) {
        if (!sepay.enabled() || !"in".equals(transfer.transferType())
                || !sepay.accountNumber().equals(transfer.accountNumber())) {
            return;
        }
        String reference = transferReference(transfer);
        if (reference == null) {
            return;
        }
        var topUp = topUps.lockByReference(reference).orElse(null);
        if (topUp == null || topUp.status() == WalletTopUp.Status.CREDITED) {
            return;
        }
        if (transfer.id() == null || transfer.id() <= 0 || transfer.transferAmount() == null
                || transfer.transferAmount().compareTo(BigDecimal.valueOf(topUp.amountVnd())) != 0) {
            throw new TopUpException(TopUpException.Kind.CONFLICT, "Giao dịch SePay không khớp yêu cầu nạp.");
        }
        lockAccount(topUp.username());
        if (entities.find(SepayReceipt.class, transfer.id()) != null) {
            throw new TopUpException(TopUpException.Kind.CONFLICT, "Giao dịch SePay đã được sử dụng.");
        }
        entities.persist(new SepayReceipt(transfer.id(), reference));
        credit(topUp);
    }

    private static String transferReference(SepayTransfer transfer) {
        String code = transfer.code() == null ? "" : transfer.code().trim().toUpperCase(Locale.ROOT);
        String content = transfer.content() == null ? "" : transfer.content().toUpperCase(Locale.ROOT);
        var matcher = QR_REFERENCE.matcher(content);
        if (!matcher.find()) {
            return isQr(code) ? code : null;
        }
        String reference = matcher.group();
        return matcher.find() || (isQr(code) && !code.equals(reference)) ? null : reference;
    }

    private void credit(WalletTopUp topUp) {
        var wallet = wallets.findById(topUp.username())
                .orElseThrow(() -> new TopUpException(TopUpException.Kind.CONFLICT, "Chưa có ví cho tài khoản này."));
        wallet.credit(topUp.amountVnd());
        topUp.markCredited(wallet.balanceVnd(), now());
    }

    private void lockAccount(String username) {
        accounts.lockForWalletUpdate(username)
                .orElseThrow(() -> new TopUpException(TopUpException.Kind.NOT_FOUND, "Không tìm thấy tài khoản."));
    }

    private void requireLocalMode() {
        if (!local.enabled()) {
            throw new TopUpException(TopUpException.Kind.UNAVAILABLE, "Nạp tiền thử chỉ mở ở chế độ cục bộ.");
        }
    }

    private TopUpView view(WalletTopUp topUp) {
        boolean qr = isQr(topUp.reference());
        TopUpQr payment = null;
        if (qr && sepay.enabled() && topUp.status() == WalletTopUp.Status.PENDING) {
            String imageUrl = UriComponentsBuilder.fromUriString("https://img.vietqr.io/image/{bin}-{account}-qr_only.png")
                    .queryParam("amount", topUp.amountVnd())
                    .queryParam("addInfo", topUp.reference())
                    .buildAndExpand(sepay.bankBin(), sepay.accountNumber()).toUriString();
            payment = new TopUpQr(imageUrl, sepay.bankBin(), sepay.accountNumber(), sepay.accountName());
        }
        return new TopUpView(topUp.reference(), topUp.amountVnd(), topUp.status().name(),
                topUp.balanceAfterVnd(), topUp.createdAt(), topUp.creditedAt(), qr ? "QR" : "LOCAL", payment);
    }

    private static boolean isQr(String reference) {
        return QR_REFERENCE.matcher(reference).matches();
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
