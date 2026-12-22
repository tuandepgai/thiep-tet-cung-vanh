package vn.thiep_tet_cung_vanh.home.configuration;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import vn.thiep_tet_cung_vanh.home.dto.HomeContent;
import vn.thiep_tet_cung_vanh.home.dto.HomeContent.Media;
import vn.thiep_tet_cung_vanh.home.service.HomeContentSource;

@Configuration(proxyBeanMethods = false)
public class HomeContentConfiguration {
    @Bean
    @Profile("preview")
    HomeContentSource previewHomeContent() {
        return HomeContentConfiguration::initial;
    }

    public static HomeContent initial() {
        var banners = List.of(
                new Media("/assets/bn-vanh.jpg", "#canh", "Vanh Vlogs xác nhận hợp tác Thiệp Tết Idol"),
                new Media("/assets/bn-ff.jpg", "#suu-tam", "Sự kiện gom đủ bộ game thủ nhận suất thi đấu và mô hình chibi")
        );
        return new HomeContent(
                "Thiệp Tết cùng Vanh",
                "Tải 1 ảnh chân dung, chọn gói, nhận thiệp vẽ bạn cùng Vanh Vlogs trong khoảng 1 phút. "
                        + "Gom đủ bộ để đổi “Mô hình bạn và Idol”, đủ bộ game thủ còn có suất thi đấu / chơi game cùng Vanh.",
                "Dự án hợp tác giữa DYN Việt Nam và Vanh Vlogs. Thiệp được thiết kế bởi DYN Việt Nam - có sự hỗ trợ từ AI.",
                "Ảnh của bạn chỉ dùng để vẽ thiệp, đăng công khai khi bạn đồng ý.",
                true, null, banners, banners
        );
    }
}
