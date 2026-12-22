package vn.thiep_tet_cung_vanh.catalog.dto;

import java.util.List;

public record CardCatalog(List<CardPackage> packages, List<Scene> scenes, int everydayPercent) {
    public record CardPackage(int code, int priceVnd, String label, String description,
                       int minStars, int maxStars, boolean randomDraw) {}

    public record Scene(String code, String title, String category, boolean rare) {}
}
