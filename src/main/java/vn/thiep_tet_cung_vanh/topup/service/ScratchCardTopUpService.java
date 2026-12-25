package vn.thiep_tet_cung_vanh.topup.service;

import vn.thiep_tet_cung_vanh.topup.dto.ScratchCardRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpView;

public interface ScratchCardTopUpService {
    boolean enabled();

    TopUpView submit(String username, ScratchCardRequest request);

    /** Chỉ gọi từ bộ tích hợp sau khi đã xác thực kết quả của đối tác. */
    TopUpView settle(String reference, ScratchCardGateway.Outcome outcome);
}
