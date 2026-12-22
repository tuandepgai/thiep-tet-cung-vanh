package vn.thiep_tet_cung_vanh.home;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class HomeController {
    private static final List<ProductRow> CATALOG = List.of(
            new ProductRow("Thiệp Tết đời thường", scenes("v", "49", List.of(
                    "Cùng gói bánh chưng", "Lì xì đầu năm", "Lái xe đi chúc Tết",
                    "Vlog Tết cùng fan", "Hồi chiều trời mưa"), Set.of())),
            new ProductRow("Thiệp Tết game thủ", scenes("g", "99", List.of(
                    "Live đêm giao thừa", "Mở rương may mắn", "Sảnh chờ chọn đồ Tết",
                    "Leo rank đêm 30", "Tết trên sân thượng"), Set.of(2, 3, 5))),
            new ProductRow("Gói thiệp cùng Vanh", List.of(
                    new Product("Thiệp khung bạc 1–2 sao", "Tự chọn cảnh · chỉ Vanh", "29.000đ", "v2-29", ""),
                    new Product("Thiệp khung vàng 3–4 sao", "Quay cảnh mới · cặp Idol · tính vào bộ", "49.000đ", "v1-49", "BÁN CHẠY"),
                    new Product("Thiệp khung holo 5 sao", "Bản đặc biệt · tính vào bộ 5 sao", "99.000đ", "g2-99", "ĐẶC BIỆT"),
                    new Product("Nạp thẻ cào, chuyển khoản", "Cộng đủ mệnh giá · shop chịu phí", "Nạp ngay", "", "")
            ))
    );

    private final HomeContentSource contentSource;

    HomeController(HomeContentSource contentSource) {
        this.contentSource = contentSource;
    }

    @GetMapping("/")
    String home(Model model) {
        var content = contentSource.get();
        String title = content.title();
        boolean endsWithVanh = title.endsWith(" Vanh");
        model.addAttribute("content", content);
        model.addAttribute("titleLead", endsWithVanh ? title.substring(0, title.length() - 4) : title);
        model.addAttribute("titleAccent", endsWithVanh ? "Vanh" : "");
        model.addAttribute("catalog", CATALOG);
        return "home";
    }

    private static List<Product> scenes(String group, String previewTier, List<String> titles, Set<Integer> rare) {
        return IntStream.rangeClosed(1, titles.size())
                .mapToObj(i -> new Product(titles.get(i - 1),
                        group.equals("v") ? "Cảnh đời thường" : "Cảnh game thủ",
                        "29.000đ", group + i + "-" + previewTier, rare.contains(i) ? "HOT" : ""))
                .toList();
    }

    record ProductRow(String title, List<Product> items) {}

    record Product(String title, String description, String price, String image, String badge) {
        public String imagePath() {
            return "/assets/the/vanh-" + image + ".jpg";
        }
    }
}

@Configuration(proxyBeanMethods = false)
@Profile("preview")
class PreviewHomeConfiguration {
    @Bean
    HomeContentSource previewHomeContent() {
        return HomeContent::initial;
    }
}
