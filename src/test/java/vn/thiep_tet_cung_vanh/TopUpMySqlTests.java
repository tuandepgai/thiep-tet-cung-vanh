package vn.thiep_tet_cung_vanh;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountService;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;
import vn.thiep_tet_cung_vanh.topup.dto.SepayTransfer;
import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpRequest;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;
import vn.thiep_tet_cung_vanh.topup.service.TopUpService;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardGateway;
import vn.thiep_tet_cung_vanh.topup.service.ScratchCardTopUpService;

@SpringBootTest(properties = {"app.checkout.local-portrait-verification=false",
        "server.address=127.0.0.1", "app.wallet.sepay.enabled=true", "app.wallet.sepay.demo=true",
        "app.wallet.sepay.bank-bin=970436", "app.wallet.sepay.account-number=0000000000",
        "app.wallet.sepay.account-name=TAI KHOAN TEST", "app.wallet.sepay.webhook-key=sample-local-webhook-key-for-tests"})
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_CHECKOUT_TEST", matches = "true")
class TopUpMySqlTests {
    @Autowired TopUpService topUps;
    @Autowired ScratchCardTopUpService scratchCards;
    @Autowired AccountService accountService;
    @Autowired CustomerAccountRepository accounts;
    @Autowired CustomerWalletRepository wallets;
    @Autowired EntityManager entities;
    @Autowired PlatformTransactionManager transactions;

    @TestConfiguration(proxyBeanMethods = false)
    static class ScratchCardTestProvider {
        @Bean
        ScratchCardGateway pendingCardGateway() {
            return (reference, request) -> new ScratchCardGateway.Outcome(ScratchCardGateway.Status.PENDING, 0);
        }
    }

    @Test
    void scratchCardsCreditOnceOnlyWhenConfirmedAtTheRequestedDenomination() {
        String username = "test_card_" + UUID.randomUUID().toString().substring(0, 8);
        try {
            accountService.register(new RegistrationRequest(username, "Test nạp thẻ", "Wallet-Test-2026"));
            var request = new ScratchCardRequest(UUID.randomUUID(), ScratchCardRequest.Carrier.VIETTEL,
                    50_000, "VP" + UUID.randomUUID().toString().substring(0, 8), "123456789");
            var pending = scratchCards.submit(username, request);
            assertThat(pending.status()).isEqualTo("PENDING");
            assertThat(topUps.load(username).scratchCardEnabled()).isTrue();
            assertThat(topUps.load(username).balanceVnd()).isZero();
            assertThat(scratchCards.submit(username, request)).isEqualTo(pending);
            var duplicate = new ScratchCardRequest(UUID.randomUUID(), request.carrier(), request.amountVnd(),
                    request.serial(), request.pin());
            assertThatThrownBy(() -> scratchCards.submit(username, duplicate)).isInstanceOf(TopUpException.class);

            var valid = new ScratchCardGateway.Outcome(ScratchCardGateway.Status.ACCEPTED, 50_000);
            var credited = scratchCards.settle(pending.reference(), valid);
            assertThat(scratchCards.settle(pending.reference(), valid)).isEqualTo(credited);
            assertThat(credited.status()).isEqualTo("CREDITED");

            var other = scratchCards.submit(username, new ScratchCardRequest(UUID.randomUUID(), request.carrier(),
                    100_000, "VP" + UUID.randomUUID().toString().substring(0, 8), request.pin()));
            assertThat(scratchCards.settle(other.reference(), valid).status()).isEqualTo("WRONG_VALUE");
            assertThat(topUps.load(username).balanceVnd()).isEqualTo(50_000);
            assertThat(topUps.load(username).transactions()).allMatch(entry -> entry.method().equals("CARD"));
        } finally {
            new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                entities.createNativeQuery("""
                        DELETE FROM wallet_scratch_card_attempts
                        WHERE reference IN (SELECT reference FROM wallet_topups WHERE username = :username)
                        """).setParameter("username", username).executeUpdate();
                entities.createNativeQuery("DELETE FROM wallet_topups WHERE username = :username")
                        .setParameter("username", username).executeUpdate();
            });
            wallets.deleteById(username);
            accounts.deleteById(username);
        }
    }

    @Test
    void qrRequiresMatchingIncomingTransferAndAnUnusedSepayTransaction() {
        String username = "test_qr_" + UUID.randomUUID().toString().substring(0, 8);
        long transactionId = UUID.randomUUID().getLeastSignificantBits() & Long.MAX_VALUE;
        try {
            accountService.register(new RegistrationRequest(username, "Test nạp QR", "Wallet-Test-2026"));
            var request = new TopUpRequest(UUID.randomUUID(), 50_000);
            var pending = topUps.openQrTopUp(username, request);
            assertThat(pending.status()).isEqualTo("PENDING");
            assertThat(pending.qr().imageUrl()).contains(pending.reference(), "amount=50000");
            assertThat(topUps.openQrTopUp(username, request)).isEqualTo(pending);

            String content = "NAP " + pending.reference();
            topUps.acceptSepayTransfer(new SepayTransfer(transactionId, "0000000001", null, content,
                    "in", BigDecimal.valueOf(50_000)));
            topUps.acceptSepayTransfer(new SepayTransfer(transactionId, "0000000000", null, content,
                    "out", BigDecimal.valueOf(50_000)));
            assertThatThrownBy(() -> topUps.acceptSepayTransfer(new SepayTransfer(transactionId, "0000000000",
                    null, content, "in", BigDecimal.valueOf(49_999))))
                    .isInstanceOf(TopUpException.class);
            assertThat(topUps.load(username).balanceVnd()).isZero();

            var transfer = new SepayTransfer(transactionId, "0000000000", null, content, "in", BigDecimal.valueOf(50_000));
            topUps.acceptSepayTransfer(transfer);
            topUps.acceptSepayTransfer(transfer);
            assertThat(topUps.load(username).transactions()).singleElement().satisfies(credited -> {
                assertThat(credited.status()).isEqualTo("CREDITED");
                assertThat(credited.balanceAfterVnd()).isEqualTo(50_000);
            });
            var other = topUps.openQrTopUp(username, new TopUpRequest(UUID.randomUUID(), 50_000));
            assertThatThrownBy(() -> topUps.acceptSepayTransfer(new SepayTransfer(transactionId, "0000000000",
                    other.reference(), other.reference(), "in", BigDecimal.valueOf(50_000))))
                    .isInstanceOf(TopUpException.class);
            assertThat(topUps.load(username).balanceVnd()).isEqualTo(50_000);
        } finally {
            new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                entities.createNativeQuery("DELETE FROM wallet_sepay_receipts WHERE transaction_id = :id")
                        .setParameter("id", transactionId).executeUpdate();
                entities.createNativeQuery("DELETE FROM wallet_topups WHERE username = :username")
                        .setParameter("username", username).executeUpdate();
            });
            wallets.deleteById(username);
            accounts.deleteById(username);
        }
    }
}
