package vn.thiep_tet_cung_vanh.home.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.home.entity.HomeSettings;

@Profile("!preview")
public interface HomeSettingsRepository extends JpaRepository<HomeSettings, Byte> {
    // Kết quả bằng 1 khi đây là lần tạo cấu hình đầu tiên và cần nhập các ảnh mặc định.
    @Modifying
    @Query(value = """
            INSERT IGNORE INTO home_settings
                (id, hero_title, hero_description, footer_about, footer_privacy, popup_enabled)
            VALUES (:id, :title, :description, :about, :privacy, :popup)
            """, nativeQuery = true)
    int insertInitial(@Param("id") byte id, @Param("title") String title, @Param("description") String description,
                      @Param("about") String about, @Param("privacy") String privacy, @Param("popup") boolean popup);
}
