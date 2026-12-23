package vn.thiep_tet_cung_vanh.topup.service;

import vn.thiep_tet_cung_vanh.topup.dto.SepayTransfer;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpPage;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpRequest;
import vn.thiep_tet_cung_vanh.topup.dto.TopUpView;

public interface TopUpService {
    TopUpPage load(String username);
    TopUpView openLocalTopUp(String username, TopUpRequest request);
    TopUpView openQrTopUp(String username, TopUpRequest request);
    TopUpView confirmLocalTopUp(String username, String reference);
    void acceptSepayTransfer(SepayTransfer transfer);
}
