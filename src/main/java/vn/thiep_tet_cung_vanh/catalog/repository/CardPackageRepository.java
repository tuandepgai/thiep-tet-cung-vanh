package vn.thiep_tet_cung_vanh.catalog.repository;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.catalog.entity.CardPackageEntity;

@Profile("!preview")
public interface CardPackageRepository extends JpaRepository<CardPackageEntity, Short> {
    List<CardPackageEntity> findAllByActiveTrueOrderByCode();

    // Chỉ bổ sung gói mặc định còn thiếu để giữ giá và trạng thái đã chỉnh trong MySQL.
    @Modifying
    @Query(value = """
            INSERT INTO card_packages (code, price_vnd, label, description, min_stars, max_stars, random_draw)
            VALUES (:code, :price, :label, :description, :minStars, :maxStars, :randomDraw)
            ON DUPLICATE KEY UPDATE code = card_packages.code
            """, nativeQuery = true)
    void insertInitial(@Param("code") int code, @Param("price") int price, @Param("label") String label,
                       @Param("description") String description, @Param("minStars") int minStars,
                       @Param("maxStars") int maxStars, @Param("randomDraw") boolean randomDraw);
}
