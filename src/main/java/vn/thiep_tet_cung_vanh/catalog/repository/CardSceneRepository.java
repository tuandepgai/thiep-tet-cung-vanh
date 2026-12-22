package vn.thiep_tet_cung_vanh.catalog.repository;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.catalog.entity.CardSceneEntity;

@Profile("!preview")
public interface CardSceneRepository extends JpaRepository<CardSceneEntity, String> {
    List<CardSceneEntity> findAllByActiveTrueOrderBySortOrderAscCodeAsc();

    @Modifying
    @Query(value = """
            INSERT INTO card_scenes (code, title, category, rare, sort_order)
            VALUES (:code, :title, :category, :rare, :sortOrder)
            ON DUPLICATE KEY UPDATE code = card_scenes.code
            """, nativeQuery = true)
    void insertInitial(@Param("code") String code, @Param("title") String title,
                       @Param("category") String category, @Param("rare") boolean rare,
                       @Param("sortOrder") int sortOrder);
}
