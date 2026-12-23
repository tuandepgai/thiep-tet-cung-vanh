package vn.thiep_tet_cung_vanh.topup.dto;

import java.util.UUID;

public record TopUpRequest(UUID idempotencyKey, long amountVnd) {}
