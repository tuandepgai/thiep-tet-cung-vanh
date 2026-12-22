package vn.thiep_tet_cung_vanh.account.service;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import vn.thiep_tet_cung_vanh.account.dto.AccountView;
import vn.thiep_tet_cung_vanh.account.dto.LoginRequest;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;

public interface AccountService {
    AuthenticatedAccount register(RegistrationRequest request);

    AuthenticatedAccount login(LoginRequest request);

    Optional<AccountView> findAccount(String username);

    record AuthenticatedAccount(Authentication authentication, AccountView account) {}
}
