package vn.thiep_tet_cung_vanh.home.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "home_media")
public class HomeMedia {
    @EmbeddedId
    private MediaKey id;
    private String imagePath;
    private String targetUrl;
    private String altText;

    protected HomeMedia() {}

    public HomeMedia(byte settingsId, String placement, int sortOrder, String imagePath, String targetUrl, String altText) {
        id = new MediaKey(settingsId, placement, sortOrder);
        this.imagePath = imagePath;
        this.targetUrl = targetUrl;
        this.altText = altText;
    }

    public String imagePath() {
        return imagePath;
    }

    public String targetUrl() {
        return targetUrl;
    }

    public String altText() {
        return altText;
    }

    @Embeddable
    public static class MediaKey implements Serializable {
        private byte settingsId;
        private String placement;
        private int sortOrder;

        protected MediaKey() {}

        MediaKey(byte settingsId, String placement, int sortOrder) {
            this.settingsId = settingsId;
            this.placement = placement;
            this.sortOrder = sortOrder;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof MediaKey key && settingsId == key.settingsId && sortOrder == key.sortOrder
                    && Objects.equals(placement, key.placement);
        }

        @Override
        public int hashCode() {
            return Objects.hash(settingsId, placement, sortOrder);
        }
    }
}
