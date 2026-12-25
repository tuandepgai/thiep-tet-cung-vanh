package vn.thiep_tet_cung_vanh.topup.dto;

import java.util.List;

public record TopUpPage(long balanceVnd, boolean qrEnabled, boolean qrDemo, boolean scratchCardEnabled,
                        List<TopUpView> transactions) {}
