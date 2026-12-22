package vn.thiep_tet_cung_vanh.home.dto;

import java.util.List;

public record HomeContent(
        String title, String description, String footerAbout, String footerPrivacy,
        boolean popupEnabled, String busyMessage, List<Media> banners, List<Media> popupItems
) {
    public record Media(String image, String link, String alt) {}
}
