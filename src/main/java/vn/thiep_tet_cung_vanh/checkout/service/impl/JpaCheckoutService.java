package vn.thiep_tet_cung_vanh.checkout.service.impl;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog;
import vn.thiep_tet_cung_vanh.catalog.service.CatalogService;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutQuote;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutReceipt;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutRequest;
import vn.thiep_tet_cung_vanh.checkout.entity.CheckoutOrder;
import vn.thiep_tet_cung_vanh.checkout.entity.CheckoutOrderItem;
import vn.thiep_tet_cung_vanh.checkout.entity.WalletPayment;
import vn.thiep_tet_cung_vanh.checkout.repository.CheckoutOrderItemRepository;
import vn.thiep_tet_cung_vanh.checkout.repository.CheckoutOrderRepository;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;
import vn.thiep_tet_cung_vanh.checkout.repository.WalletPaymentRepository;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutException;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutService;
import vn.thiep_tet_cung_vanh.checkout.service.PortraitVerifier;
import vn.thiep_tet_cung_vanh.home.service.HomeContentSource;

@Service
@Profile("!preview")
class JpaCheckoutService implements CheckoutService {
    private final CustomerAccountRepository accounts;
    private final CustomerWalletRepository wallets;
    private final CheckoutOrderRepository orders;
    private final CheckoutOrderItemRepository orderItems;
    private final WalletPaymentRepository payments;
    private final CatalogService catalogs;
    private final HomeContentSource home;
    private final ObjectProvider<PortraitVerifier> verifiers;
    private final JsonMapper json;

    JpaCheckoutService(CustomerAccountRepository accounts, CustomerWalletRepository wallets, CheckoutOrderRepository orders,
                       CheckoutOrderItemRepository orderItems, WalletPaymentRepository payments, CatalogService catalogs,
                       HomeContentSource home, ObjectProvider<PortraitVerifier> verifiers, JsonMapper json) {
        this.accounts = accounts;
        this.wallets = wallets;
        this.orders = orders;
        this.orderItems = orderItems;
        this.payments = payments;
        this.catalogs = catalogs;
        this.home = home;
        this.verifiers = verifiers;
        this.json = json;
    }

    @Override
    public long balance(String username) {
        return wallets.findById(username).map(wallet -> wallet.balanceVnd()).orElse(0L);
    }

    @Override
    @Transactional(readOnly = true)
    public CheckoutQuote quote(String username, List<CheckoutRequest.Item> items) {
        var lines = price(items, catalogs.getCatalog());
        return new CheckoutQuote(lines.stream().map(line -> new CheckoutQuote.Line(line.cardPackage().code(),
                line.scene() == null ? null : line.scene().code(),
                line.scene() == null ? line.cardPackage().label() : line.scene().title(),
                line.cardPackage().priceVnd())).toList(), total(lines), balance(username), availableVerifier() != null);
    }

    @Override
    @Transactional
    public CheckoutReceipt payWithWallet(String username, CheckoutRequest request, MultipartFile portrait) {
        String printName = request.printName() == null ? "" : request.printName().strip();
        if (request.idempotencyKey() == null || printName.isBlank() || printName.codePointCount(0, printName.length()) > 24
                || !request.ageConfirmed() || !request.imageConsent() || !request.guardianConsent()) {
            throw invalid("Nhập tên in hợp lệ và xác nhận đủ ba điều kiện bắt buộc.");
        }
        byte[] raw = readPortrait(portrait);
        String fingerprint = fingerprint(request, raw);
        // Khóa tài khoản để tuần tự hóa trừ tiền, cấp vòng quay và kiểm tra yêu cầu gửi lại.
        accounts.lockForWalletUpdate(username).orElseThrow(() -> conflict("Tài khoản hiện không khả dụng."));
        var existing = orders.findByUsernameAndIdempotencyKey(username, request.idempotencyKey().toString());
        if (existing.isPresent()) {
            var order = existing.get();
            if (!order.requestHash().equals(fingerprint)) throw conflict("Mã thanh toán đã được dùng cho dữ liệu khác.");
            return receipt(order, payments.findById(order.id()).orElseThrow(),
                    orderItems.findByOrderIdOrderById(order.id()), catalogs.getCatalog());
        }

        var catalog = catalogs.getCatalog();
        var lines = price(request.items(), catalog);
        long totalVnd = total(lines);
        if (request.expectedTotalVnd() != totalVnd) throw conflict("Giá đã đổi. Vui lòng mở lại thanh toán để xem giá mới.");
        var verifier = availableVerifier();
        if (verifier == null) {
            throw new CheckoutException(CheckoutException.Kind.UNAVAILABLE, "Chưa thể xác minh ảnh để thu tiền.");
        }
        var wallet = wallets.findById(username).filter(item -> item.balanceVnd() >= totalVnd)
                .orElseThrow(() -> conflict("Số dư không đủ để thanh toán."));
        byte[] verifiedPortrait = CheckoutPortrait.verify(raw, verifier);
        var now = Instant.now();
        String orderId = UUID.randomUUID().toString();
        var order = orders.saveAndFlush(new CheckoutOrder(orderId, username, fingerprint, totalVnd, printName,
                verifiedPortrait, request.idempotencyKey().toString(), request.publishConsent(), now));
        var drawn = drawCards(username, orderId, lines, catalog);
        orderItems.saveAll(drawn);
        wallet.debit(totalVnd);
        var payment = payments.save(new WalletPayment(orderId, username, totalVnd, wallet.balanceVnd(), now));
        return receipt(order, payment, drawn, catalog);
    }

    private PortraitVerifier availableVerifier() {
        String notice = home.loadContent().busyMessage();
        return notice == null || notice.isBlank() ? verifiers.getIfAvailable() : null;
    }

    private List<CheckoutOrderItem> drawCards(String username, String orderId, List<Line> lines, CardCatalog catalog) {
        var rounds = new HashMap<Integer, DrawRound>();
        var result = new ArrayList<CheckoutOrderItem>();
        for (var line : lines) {
            var cardPackage = line.cardPackage();
            CardCatalog.Scene scene = line.scene();
            int round = 0;
            if (cardPackage.randomDraw()) {
                var state = rounds.computeIfAbsent(cardPackage.code(), code -> {
                    int latest = orderItems.latestRound(username, code);
                    return new DrawRound(latest, new HashSet<>(orderItems.scenesInRound(username, code, latest)));
                });
                var remaining = catalog.scenes().stream().filter(item -> !state.seen.contains(item.code())).toList();
                if (remaining.isEmpty()) {
                    state.number++;
                    state.seen.clear();
                    remaining = catalog.scenes();
                }
                scene = drawScene(remaining, catalog.everydayPercent());
                state.seen.add(scene.code());
                round = state.number;
            }
            result.add(new CheckoutOrderItem(orderId, username, cardPackage.code(), scene.code(),
                    cardPackage.priceVnd(), scene.rare() ? cardPackage.maxStars() : cardPackage.minStars(), round));
        }
        return result;
    }

    private static CardCatalog.Scene drawScene(List<CardCatalog.Scene> choices, int everydayPercent) {
        var everyday = choices.stream().filter(scene -> "everyday".equals(scene.category())).toList();
        var gaming = choices.stream().filter(scene -> !"everyday".equals(scene.category())).toList();
        var random = ThreadLocalRandom.current();
        if (everyday.isEmpty() || gaming.isEmpty()) return choices.get(random.nextInt(choices.size()));
        var group = random.nextInt(100) < everydayPercent ? everyday : gaming;
        return group.get(random.nextInt(group.size()));
    }

    private static List<Line> price(List<CheckoutRequest.Item> items, CardCatalog catalog) {
        if (items == null || items.isEmpty() || items.size() > 20 || catalog.scenes().isEmpty()) {
            throw invalid("Chọn từ 1 đến 20 thiệp.");
        }
        return items.stream().map(item -> {
            if (item == null) throw invalid("Mục thiệp không hợp lệ.");
            var cardPackage = catalog.packages().stream().filter(p -> p.code() == item.packageCode()).findFirst()
                    .orElseThrow(() -> invalid("Gói thiệp không còn mở bán."));
            if (cardPackage.priceVnd() <= 0) throw invalid("Giá gói thiệp không hợp lệ.");
            if (cardPackage.randomDraw()) {
                if (item.sceneCode() != null) throw invalid("Gói quay cảnh không nhận cảnh chọn sẵn.");
                return new Line(cardPackage, null);
            }
            var scene = catalog.scenes().stream().filter(s -> s.code().equals(item.sceneCode())).findFirst()
                    .orElseThrow(() -> invalid("Hãy chọn một cảnh đang mở cho gói này."));
            return new Line(cardPackage, scene);
        }).toList();
    }

    private static long total(List<Line> lines) {
        return lines.stream().mapToLong(line -> line.cardPackage().priceVnd()).sum();
    }

    private static CheckoutReceipt receipt(CheckoutOrder order, WalletPayment payment, List<CheckoutOrderItem> items,
                                           CardCatalog catalog) {
        var titles = new HashMap<String, String>();
        for (var scene : catalog.scenes()) {
            titles.put(scene.code(), scene.title());
        }
        return new CheckoutReceipt(order.id(), order.totalVnd(), payment.balanceAfterVnd(), items.stream()
                .map(item -> new CheckoutReceipt.Card(item.packageCode(), item.sceneCode(), item.stars(),
                        titles.getOrDefault(item.sceneCode(), item.sceneCode()))).toList());
    }

    private static byte[] readPortrait(MultipartFile portrait) {
        if (portrait.isEmpty() || portrait.getSize() > 5L * 1024 * 1024) throw CheckoutPortrait.invalidImage();
        try {
            return portrait.getBytes();
        } catch (IOException invalid) {
            throw CheckoutPortrait.invalidImage();
        }
    }

    private String fingerprint(CheckoutRequest request, byte[] image) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(json.writeValueAsBytes(request));
            return HexFormat.of().formatHex(digest.digest(image));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }

    private static CheckoutException invalid(String message) {
        return new CheckoutException(CheckoutException.Kind.INVALID_INPUT, message);
    }

    private static CheckoutException conflict(String message) {
        return new CheckoutException(CheckoutException.Kind.CONFLICT, message);
    }

    private record Line(CardCatalog.CardPackage cardPackage, CardCatalog.Scene scene) {}

    private static class DrawRound {
        private int number;
        private final Set<String> seen;
        private DrawRound(int number, Set<String> seen) {
            this.number = number;
            this.seen = seen;
        }
    }
}
