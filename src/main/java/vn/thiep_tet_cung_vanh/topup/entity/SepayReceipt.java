package vn.thiep_tet_cung_vanh.topup.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wallet_sepay_receipts")
public class SepayReceipt {
    @Id
    private Long transactionId;
    private String topUpReference;

    protected SepayReceipt() {}

    public SepayReceipt(long transactionId, String topUpReference) {
        this.transactionId = transactionId;
        this.topUpReference = topUpReference;
    }
}
