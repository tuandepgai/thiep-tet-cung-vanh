package vn.thiep_tet_cung_vanh.home.entity;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "home_settings")
public class HomeSettings {
    @Id
    private byte id;
    private String heroTitle;
    private String heroDescription;
    private String footerAbout;
    private String footerPrivacy;
    private boolean popupEnabled;
    private String busyMessage;

    protected HomeSettings() {}

    public String heroTitle() {
        return heroTitle;
    }

    public String heroDescription() {
        return heroDescription;
    }

    public String footerAbout() {
        return footerAbout;
    }

    public String footerPrivacy() {
        return footerPrivacy;
    }

    public boolean popupEnabled() {
        return popupEnabled;
    }

    public String busyMessage() {
        return busyMessage;
    }
}
