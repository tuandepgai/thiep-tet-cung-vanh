package vn.thiep_tet_cung_vanh.account.service;

import java.util.Optional;

import vn.thiep_tet_cung_vanh.account.dto.AccountView;
import vn.thiep_tet_cung_vanh.account.dto.LoginRequest;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;

public interface AccountService {
    AccountView register(RegistrationRequest request);

    AccountView login(LoginRequest request);

    Optional<AccountView> findAccount(String username);

}
