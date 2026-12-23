package vn.thiep_tet_cung_vanh.home.dto;

import java.util.List;

public record HomeResponse(HomeContent content, List<HomeResponse.ProductRow> catalog) {
    public record ProductRow(String title, List<Product> items) {}

    public record Product(String title, String description, String price, String imageUrl, String badge,
                          Integer packageCode, String sceneCode) {}
}
