package vn.thiep_tet_cung_vanh.checkout.dto;

import java.util.List;
import java.util.UUID;

public record CheckoutRequest(UUID idempotencyKey, List<Item> items, long expectedTotalVnd, String printName,
                              boolean ageConfirmed, boolean imageConsent, boolean guardianConsent, boolean publishConsent) {
    public record Item(int packageCode, String sceneCode) {}
}
