package vn.thiep_tet_cung_vanh.home.service.impl;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import vn.thiep_tet_cung_vanh.home.dto.HomeResponse;
import vn.thiep_tet_cung_vanh.home.dto.HomeResponse.Product;
import vn.thiep_tet_cung_vanh.home.dto.HomeResponse.ProductRow;
import vn.thiep_tet_cung_vanh.home.service.HomeContentSource;
import vn.thiep_tet_cung_vanh.home.service.HomeService;

@Service
class DefaultHomeService implements HomeService {
    private static final List<ProductRow> CATALOG = List.of(
            new ProductRow("Thiệp Tết đời thường", scenes("v", "49", List.of(
                    "Cùng gói bánh chưng", "Lì xì đầu năm", "Lái xe đi chúc Tết",
                    "Vlog Tết cùng fan", "Hồi chiều trời mưa"), Set.of())),
            new ProductRow("Thiệp Tết game thủ", scenes("g", "99", List.of(
                    "Live đêm giao thừa", "Mở rương may mắn", "Sảnh chờ chọn đồ Tết",
                    "Leo rank đêm 30", "Tết trên sân thượng"), Set.of(2, 3, 5))),
            new ProductRow("Gói thiệp cùng Vanh", List.of(
                    new Product("Thiệp khung bạc 1–2 sao", "Tự chọn cảnh · chỉ Vanh", "29.000đ", cardImage("v2-29"), "", 29, null),
                    new Product("Thiệp khung vàng 3–4 sao", "Quay cảnh mới · cặp Idol · tính vào bộ", "49.000đ", cardImage("v1-49"), "BÁN CHẠY", 49, null),
                    new Product("Thiệp khung holo 5 sao", "Bản đặc biệt · tính vào bộ 5 sao", "99.000đ", cardImage("g2-99"), "ĐẶC BIỆT", 99, null),
                    new Product("Nạp thẻ cào, chuyển khoản", "Cộng đủ mệnh giá · shop chịu phí", "Nạp ngay", null, "", null, null)
            ))
    );

    private final HomeContentSource contentSource;

    DefaultHomeService(HomeContentSource contentSource) {
        this.contentSource = contentSource;
    }

    @Override
    public HomeResponse getHome() {
        return new HomeResponse(contentSource.loadContent(), CATALOG);
    }

    private static List<Product> scenes(String group, String previewTier, List<String> titles, Set<Integer> rare) {
        return IntStream.rangeClosed(1, titles.size())
                .mapToObj(i -> new Product(titles.get(i - 1),
                        group.equals("v") ? "Cảnh đời thường" : "Cảnh game thủ",
                        "29.000đ", cardImage(group + i + "-" + previewTier), rare.contains(i) ? "HOT" : "",
                        29, group.toUpperCase(Locale.ROOT) + i))
                .toList();
    }

    private static String cardImage(String code) {
        return "/assets/the/vanh-" + code + ".jpg";
    }
}
