package vn.thiep_tet_cung_vanh.topup.dto;

import java.time.Instant;

public record TopUpView(String reference, long amountVnd, String status, Long balanceAfterVnd,
                        Instant createdAt, Instant creditedAt, String method, TopUpQr qr) {}
