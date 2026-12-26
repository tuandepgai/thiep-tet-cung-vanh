package vn.thiep_tet_cung_vanh.checkout.dto;

import java.util.List;

public record CheckoutReceipt(String orderId, long totalVnd, long balanceVnd, List<Card> cards) {
    public record Card(int packageCode, String sceneCode, int stars, String sceneTitle) {}
}
