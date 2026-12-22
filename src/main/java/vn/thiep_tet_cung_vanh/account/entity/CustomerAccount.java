package vn.thiep_tet_cung_vanh.account.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "customer_accounts")
public class CustomerAccount implements Persistable<String> {
    @Id
    private String username;
    private String displayName;
    private String passwordHash;

    @Transient
    private boolean newAccount = true;

    protected CustomerAccount() {}

    public CustomerAccount(String username, String displayName, String passwordHash) {
        this.username = username;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
    }

    @Override
    public String getId() {
        return username;
    }

    @Override
    public boolean isNew() {
        return newAccount;
    }

    // Tên đăng nhập đã có trước khi lưu. Tài khoản mới phải INSERT để giữ ràng buộc chống trùng.
    @PostLoad
    @PostPersist
    private void markPersisted() {
        newAccount = false;
    }

    public String username() {
        return username;
    }

    public String displayName() {
        return displayName;
    }

    public String passwordHash() {
        return passwordHash;
    }
}
