package vn.thiep_tet_cung_vanh.catalog.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "card_packages")
public class CardPackageEntity {
    @Id
    private short code;
    private int priceVnd;
    private String label;
    private String description;
    private byte minStars;
    private byte maxStars;
    private boolean randomDraw;
    private boolean active;

    protected CardPackageEntity() {}

    public short code() {
        return code;
    }

    public int priceVnd() {
        return priceVnd;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public byte minStars() {
        return minStars;
    }

    public byte maxStars() {
        return maxStars;
    }

    public boolean randomDraw() {
        return randomDraw;
    }
}
