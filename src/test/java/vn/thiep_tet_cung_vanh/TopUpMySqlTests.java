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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountService;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;
import vn.thiep_tet_cung_vanh.topup.dto.SepayTransfer;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpRequest;
import vn.thiep_tet_cung_vanh.topup.service.TopUpException;
import vn.thiep_tet_cung_vanh.topup.service.TopUpService;

@SpringBootTest(properties = {"app.wallet.local-topup=true", "app.checkout.local-portrait-verification=false",
        "server.address=127.0.0.1", "app.wallet.sepay.enabled=true", "app.wallet.sepay.demo=true",
        "app.wallet.sepay.bank-bin=970436", "app.wallet.sepay.account-number=0000000000",
        "app.wallet.sepay.account-name=TAI KHOAN TEST", "app.wallet.sepay.webhook-key=sample-local-webhook-key-for-tests"})
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_CHECKOUT_TEST", matches = "true")
class TopUpMySqlTests {
    @Autowired TopUpService topUps;
    @Autowired AccountService accountService;
    @Autowired CustomerAccountRepository accounts;
    @Autowired CustomerWalletRepository wallets;
    @Autowired EntityManager entities;
    @Autowired PlatformTransactionManager transactions;

    @Test
    void creditsOnlyTheOwnerOnceAfterConfirmation() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String owner = "test_topup_" + suffix;
        String other = "test_other_" + suffix;
        try {
            for (String username : new String[]{owner, other}) {
                accountService.register(new RegistrationRequest(username, "Test nạp", "Wallet-Test-2026"));
            }
            var request = new TopUpRequest(UUID.randomUUID(), 50_000);
            var pending = topUps.openLocalTopUp(owner, request);
            assertThat(pending.status()).isEqualTo("PENDING");
            assertThat(topUps.load(owner).balanceVnd()).isZero();
            assertThat(topUps.openLocalTopUp(owner, request).reference()).isEqualTo(pending.reference());
            assertThatThrownBy(() -> topUps.confirmLocalTopUp(other, pending.reference()))
                    .isInstanceOf(TopUpException.class);
            var credited = topUps.confirmLocalTopUp(owner, pending.reference());
            assertThat(credited.status()).isEqualTo("CREDITED");
            assertThat(credited.balanceAfterVnd()).isEqualTo(50_000);
            assertThat(topUps.confirmLocalTopUp(owner, pending.reference())).isEqualTo(credited);
            assertThat(topUps.load(owner).balanceVnd()).isEqualTo(50_000);
            assertThat(topUps.load(owner).transactions()).hasSize(1);
            assertThat(topUps.load(other).balanceVnd()).isZero();
        } finally {
            new TransactionTemplate(transactions).executeWithoutResult(tx -> entities.createNativeQuery(
                    "DELETE FROM wallet_topups WHERE username = :username").setParameter("username", owner).executeUpdate());
            for (String username : new String[]{owner, other}) {
                wallets.deleteById(username);
                accounts.deleteById(username);
            }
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
            assertThat(pending.qr().imageUrl()).contains(pending.reference(), "amount=50000");
            assertThat(topUps.openQrTopUp(username, request)).isEqualTo(pending);
            assertThatThrownBy(() -> topUps.confirmLocalTopUp(username, pending.reference()))
                    .isInstanceOf(TopUpException.class);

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
