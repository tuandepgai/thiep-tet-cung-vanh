package vn.thiep_tet_cung_vanh.topup.service;

import java.util.Objects;

import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;

/** Cổng cho bộ tích hợp đối tác đổi thẻ. Dùng mã nạp làm mã giao dịch gửi đối tác. */
public interface ScratchCardGateway {
    enum Status { PENDING, ACCEPTED, WRONG_DENOMINATION, REJECTED, MAINTENANCE }

    record Outcome(Status status, long confirmedAmountVnd) {
        public Outcome {
            Objects.requireNonNull(status);
        }
    }

    /** Trả PENDING nếu chưa có kết quả chắc chắn, kể cả khi hết thời gian chờ phản hồi. */
    Outcome submit(String reference, ScratchCardRequest request);
}
