package vn.thiep_tet_cung_vanh.checkout.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer_wallets")
public class CustomerWallet {
    @Id
    private String username;
    private long balanceVnd;

    protected CustomerWallet() {}

    public CustomerWallet(String username) {
        this.username = username;
    }

    public long balanceVnd() { return balanceVnd; }

    public void debit(long amount) { balanceVnd -= amount; }

    public void credit(long amount) { balanceVnd = Math.addExact(balanceVnd, amount); }
}
