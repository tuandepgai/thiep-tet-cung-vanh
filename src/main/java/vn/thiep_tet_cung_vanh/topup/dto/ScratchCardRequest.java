package vn.thiep_tet_cung_vanh.topup.dto;

import java.util.UUID;

public record ScratchCardRequest(UUID idempotencyKey, Carrier carrier, long amountVnd, String serial, String pin) {
    public enum Carrier { VIETTEL, VINAPHONE, MOBIFONE, GARENA }

    @Override
    public String toString() {
        return "ScratchCardRequest[carrier=" + carrier + ", amountVnd=" + amountVnd + "]";
    }
}
