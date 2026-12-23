package vn.thiep_tet_cung_vanh.checkout.dto;

import java.util.List;

public record CheckoutQuote(List<Line> items, long totalVnd, long balanceVnd, boolean walletAvailable) {
    public record Line(int packageCode, String sceneCode, String title, int priceVnd) {}
}
