package vn.thiep_tet_cung_vanh.home;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("!preview")
class MySqlHomeContent implements HomeContentSource, ApplicationRunner {
    private final JdbcClient jdbc;

    MySqlHomeContent(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var content = HomeContent.initial();
        int inserted = jdbc.sql("""
                INSERT IGNORE INTO home_settings
                    (id, hero_title, hero_description, footer_about, footer_privacy, popup_enabled)
                VALUES (1, ?, ?, ?, ?, ?)
                """)
                .params(content.title(), content.description(), content.footerAbout(),
                        content.footerPrivacy(), content.popupEnabled())
                .update();
        if (inserted == 1) {
            insertMedia("banner", content.banners());
            insertMedia("popup", content.popupItems());
        }
    }

    private void insertMedia(String placement, List<HomeContent.Media> media) {
        for (int position = 0; position < media.size(); position++) {
            var item = media.get(position);
            jdbc.sql("""
                    INSERT INTO home_media (settings_id, placement, position, image_path, target_url, alt_text)
                    VALUES (1, ?, ?, ?, ?, ?)
                    """)
                    .params(placement, position, item.image(), item.link(), item.alt())
                    .update();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public HomeContent get() {
        var banners = mediaAt("banner");
        var popupItems = mediaAt("popup");
        return jdbc.sql("""
                SELECT hero_title, hero_description, footer_about, footer_privacy, popup_enabled, busy_message
                FROM home_settings WHERE id = 1
                """).query((row, index) -> new HomeContent(
                row.getString("hero_title"), row.getString("hero_description"), row.getString("footer_about"),
                row.getString("footer_privacy"), row.getBoolean("popup_enabled"), row.getString("busy_message"),
                banners, popupItems
        )).single();
    }

    private List<HomeContent.Media> mediaAt(String placement) {
        return jdbc.sql("""
                SELECT image_path, target_url, alt_text FROM home_media
                WHERE settings_id = 1 AND placement = ? ORDER BY position
                """).param(placement)
                .query((row, index) -> new HomeContent.Media(
                        row.getString("image_path"), row.getString("target_url"), row.getString("alt_text")))
                .list();
    }
}
