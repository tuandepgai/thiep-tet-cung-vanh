package vn.thiep_tet_cung_vanh.home.service.impl;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.home.configuration.HomeContentConfiguration;
import vn.thiep_tet_cung_vanh.home.dto.HomeContent;
import vn.thiep_tet_cung_vanh.home.entity.HomeMedia;
import vn.thiep_tet_cung_vanh.home.repository.HomeMediaRepository;
import vn.thiep_tet_cung_vanh.home.repository.HomeSettingsRepository;
import vn.thiep_tet_cung_vanh.home.service.HomeContentSource;

@Service
@Profile("!preview")
class MySqlHomeContent implements HomeContentSource, ApplicationRunner {
    private static final byte SETTINGS_ID = 1;

    private final HomeSettingsRepository settings;
    private final HomeMediaRepository media;

    MySqlHomeContent(HomeSettingsRepository settings, HomeMediaRepository media) {
        this.settings = settings;
        this.media = media;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var content = HomeContentConfiguration.initial();
        int inserted = settings.insertInitial(SETTINGS_ID, content.title(), content.description(),
                content.footerAbout(), content.footerPrivacy(), content.popupEnabled());
        if (inserted == 1) {
            insertMedia("banner", content.banners());
            insertMedia("popup", content.popupItems());
        }
    }

    private void insertMedia(String placement, List<HomeContent.Media> items) {
        for (int position = 0; position < items.size(); position++) {
            var item = items.get(position);
            media.save(new HomeMedia(SETTINGS_ID, placement, position, item.image(), item.link(), item.alt()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public HomeContent loadContent() {
        var page = settings.findById(SETTINGS_ID).orElseThrow();
        return new HomeContent(page.heroTitle(), page.heroDescription(), page.footerAbout(), page.footerPrivacy(),
                page.popupEnabled(), page.busyMessage(), mediaAt("banner"), mediaAt("popup"));
    }

    private List<HomeContent.Media> mediaAt(String placement) {
        return media.orderedMedia(SETTINGS_ID, placement).stream()
                .map(item -> new HomeContent.Media(item.imagePath(), item.targetUrl(), item.altText())).toList();
    }
}
