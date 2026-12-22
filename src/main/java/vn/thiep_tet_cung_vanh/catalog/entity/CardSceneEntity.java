package vn.thiep_tet_cung_vanh.catalog.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "card_scenes")
public class CardSceneEntity {
    @Id
    private String code;
    private String title;
    private String category;
    private boolean rare;
    private int sortOrder;
    private boolean active;

    protected CardSceneEntity() {}

    public String code() {
        return code;
    }

    public String title() {
        return title;
    }

    public String category() {
        return category;
    }

    public boolean rare() {
        return rare;
    }
}
