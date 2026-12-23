package vn.thiep_tet_cung_vanh;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.UUID;
import javax.imageio.ImageIO;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountService;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutReceipt;
import vn.thiep_tet_cung_vanh.checkout.dto.CheckoutRequest;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutException;
import vn.thiep_tet_cung_vanh.checkout.service.CheckoutService;
import vn.thiep_tet_cung_vanh.checkout.service.PortraitVerifier;

@SpringBootTest(properties = "app.checkout.local-portrait-verification=false")
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_CHECKOUT_TEST", matches = "true")
class CheckoutMySqlTests {
    @Autowired CheckoutService checkout;
    @Autowired CustomerAccountRepository accounts;
    @Autowired AccountService accountService;
    @Autowired CustomerWalletRepository wallets;
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void walletDebitAndSceneDrawAreAtomicAndAnIdempotentRetryDoesNotDebitAgain() throws Exception {
        String username = "testpay_" + UUID.randomUUID().toString().substring(0, 8);
        var transactions = new TransactionTemplate(transactionManager);
        accountService.register(new RegistrationRequest(username, "Checkout test", "Test-Checkout-2026"));
        assertThat(wallets.findById(username).orElseThrow().balanceVnd()).isZero();
        transactions.executeWithoutResult(tx -> entityManager.createNativeQuery(
                "UPDATE customer_wallets SET balance_vnd = 600000 WHERE username = :username")
                .setParameter("username", username).executeUpdate());

        try {
            var items = Collections.nCopies(11, new CheckoutRequest.Item(49, null));
            assertThat(checkout.quote(username, items).totalVnd()).isEqualTo(539000);
            var request = new CheckoutRequest(UUID.randomUUID(), items, 539000, "Checkout test", true, true, true, false);
            var invalidPhoto = new MockMultipartFile("portrait", "broken.png", "image/png", new byte[]{1, 2, 3});
            assertThatThrownBy(() -> checkout.payWithWallet(username, request, invalidPhoto))
                    .isInstanceOf(CheckoutException.class);
            assertThat(checkout.balance(username)).isEqualTo(600000);

            var bytes = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(180, 180, BufferedImage.TYPE_INT_RGB), "png", bytes);
            var photo = new MockMultipartFile("portrait", "test.png", "image/png", bytes.toByteArray());
            var paid = checkout.payWithWallet(username, request, photo);
            assertThat(paid.balanceVnd()).isEqualTo(61000);
            assertThat(paid.cards().subList(0, 10)).extracting(CheckoutReceipt.Card::sceneCode).doesNotHaveDuplicates();
            assertThat(paid.cards()).hasSize(11);
            assertThat(checkout.payWithWallet(username, request, photo)).isEqualTo(paid);
            assertThat(checkout.balance(username)).isEqualTo(61000);
        } finally {
            transactions.executeWithoutResult(tx -> {
                for (String table : new String[]{"wallet_payments", "checkout_order_items", "checkout_orders", "customer_wallets"}) {
                    entityManager.createNativeQuery("DELETE FROM " + table + " WHERE username = :username")
                            .setParameter("username", username).executeUpdate();
                }
            });
            accounts.deleteById(username);
        }
    }

    @TestConfiguration
    static class TestPortraitConfiguration {
        @Bean
        PortraitVerifier testPortraitVerifier() {
            return image -> true;
        }
    }
}
