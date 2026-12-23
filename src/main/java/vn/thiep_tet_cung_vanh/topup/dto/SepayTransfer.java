package vn.thiep_tet_cung_vanh.topup.dto;

import java.math.BigDecimal;

public record SepayTransfer(Long id, String accountNumber, String code, String content,
                            String transferType, BigDecimal transferAmount) {}
