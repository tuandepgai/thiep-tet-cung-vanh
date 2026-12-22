package vn.thiep_tet_cung_vanh.catalog.configuration;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog;
import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog.CardPackage;
import vn.thiep_tet_cung_vanh.catalog.dto.CardCatalog.Scene;
import vn.thiep_tet_cung_vanh.catalog.service.CatalogService;

@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {
    @Bean
    @Profile("preview")
    CatalogService previewCatalog() {
        return CatalogConfiguration::initial;
    }

    public static final int EVERYDAY_PERCENT = 65;

    public static CardCatalog initial() {
        return new CardCatalog(
                List.of(
                        new CardPackage(29, 29000, "Khung bạc · 1 idol",
                                "Tự chọn cảnh. Để khoe, không tính vào bộ", 1, 2, false),
                        new CardPackage(49, 49000, "Khung vàng · cặp idol",
                                "Quay ra cảnh mới, tính vào bộ", 3, 4, true),
                        new CardPackage(99, 99000, "Khung holo · cặp idol + bé",
                                "Quay ra cảnh mới, tính vào bộ 5 sao", 5, 5, true)),
                List.of(
                        new Scene("V1", "Cùng gói bánh chưng", "everyday", false),
                        new Scene("V2", "Lì xì đầu năm", "everyday", false),
                        new Scene("V3", "Lái xe đi chúc Tết", "everyday", false),
                        new Scene("V4", "Vlog Tết cùng fan", "everyday", false),
                        new Scene("V5", "Hồi chiều trời mưa", "everyday", false),
                        new Scene("G1", "Live đêm giao thừa", "gaming", false),
                        new Scene("G2", "Mở rương may mắn", "gaming", true),
                        new Scene("G3", "Sảnh chờ chọn đồ Tết", "gaming", true),
                        new Scene("G4", "Leo rank đêm 30", "gaming", false),
                        new Scene("G5", "Tết trên sân thượng", "gaming", true)),
                EVERYDAY_PERCENT);
    }
}
