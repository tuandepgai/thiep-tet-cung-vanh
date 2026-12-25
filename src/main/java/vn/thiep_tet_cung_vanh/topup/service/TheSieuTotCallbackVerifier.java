package vn.thiep_tet_cung_vanh.topup.service;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;

/** Chuyển callback đã xác thực của Thẻ Siêu Tốt thành kết quả nạp thẻ nội bộ. */
public interface TheSieuTotCallbackVerifier {
    record VerifiedResult(String reference, ScratchCardGateway.Outcome outcome) {}

    /** Trả kết quả sau khi xác minh nguồn gửi và đối chiếu dữ liệu với yêu cầu nạp đã gửi đối tác. */
    Optional<VerifiedResult> verify(HttpServletRequest request);
}
