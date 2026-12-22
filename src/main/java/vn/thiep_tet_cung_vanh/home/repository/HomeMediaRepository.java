package vn.thiep_tet_cung_vanh.home.repository;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.thiep_tet_cung_vanh.home.entity.HomeMedia;

@Profile("!preview")
public interface HomeMediaRepository extends JpaRepository<HomeMedia, HomeMedia.MediaKey> {
    @Query("""
            SELECT media FROM HomeMedia media
            WHERE media.id.settingsId = :settingsId AND media.id.placement = :placement
            ORDER BY media.id.sortOrder
            """)
    List<HomeMedia> orderedMedia(@Param("settingsId") byte settingsId, @Param("placement") String placement);
}
