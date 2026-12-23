package vn.thiep_tet_cung_vanh.account.service.impl;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.thiep_tet_cung_vanh.account.dto.AccountView;
import vn.thiep_tet_cung_vanh.account.dto.LoginRequest;
import vn.thiep_tet_cung_vanh.account.dto.RegistrationRequest;
import vn.thiep_tet_cung_vanh.account.entity.CustomerAccount;
import vn.thiep_tet_cung_vanh.account.repository.CustomerAccountRepository;
import vn.thiep_tet_cung_vanh.account.service.AccountService;
import vn.thiep_tet_cung_vanh.account.service.RegistrationException;
import vn.thiep_tet_cung_vanh.checkout.entity.CustomerWallet;
import vn.thiep_tet_cung_vanh.checkout.repository.CustomerWalletRepository;

@Service
@Profile("!preview")
class JpaAccountService implements AccountService {
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._]{4,30}");

    private final CustomerAccountRepository accounts;
    private final CustomerWalletRepository wallets;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;

    JpaAccountService(CustomerAccountRepository accounts, CustomerWalletRepository wallets, PasswordEncoder encoder,
                      AuthenticationManager authenticationManager) {
        this.accounts = accounts;
        this.wallets = wallets;
        this.encoder = encoder;
        this.authenticationManager = authenticationManager;
    }

    @Override
    @Transactional
    public AccountView register(RegistrationRequest input) {
        String username = normalize(input.username());
        String displayName = input.displayName() == null ? "" : input.displayName().strip();
        String password = input.password();
        if (!USERNAME.matcher(username).matches()) {
            throw new RegistrationException(RegistrationException.Reason.INVALID_INPUT,
                    "Tên đăng nhập phải có 4–30 ký tự, gồm chữ không dấu, số, dấu chấm hoặc gạch dưới.");
        }
        if (displayName.isBlank() || displayName.codePointCount(0, displayName.length()) > 80) {
            throw new RegistrationException(RegistrationException.Reason.INVALID_INPUT,
                    "Tên hiển thị phải có từ 1 đến 80 ký tự.");
        }
        if (password == null || password.codePointCount(0, password.length()) < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RegistrationException(RegistrationException.Reason.INVALID_INPUT,
                    "Mật khẩu cần ít nhất 8 ký tự và tối đa 72 byte.");
        }
        try {
            accounts.saveAndFlush(new CustomerAccount(username, displayName, encoder.encode(password)));
        } catch (DataIntegrityViolationException error) {
            if (error instanceof DuplicateKeyException
                    || error.getMostSpecificCause() instanceof SQLException sqlError && sqlError.getErrorCode() == 1062) {
                throw new RegistrationException(RegistrationException.Reason.USERNAME_TAKEN,
                        "Tên đăng nhập đã được sử dụng.");
            }
            throw error;
        }
        // Tạo tài khoản và ví 0đ trong cùng giao dịch để không để lại tài khoản thiếu ví.
        wallets.save(new CustomerWallet(username));
        return authenticate(username, password);
    }

    @Override
    public AccountView login(LoginRequest input) {
        String username = normalize(input.username());
        String password = input.password();
        if (!USERNAME.matcher(username).matches() || password == null || password.isEmpty()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Invalid credentials");
        }
        return authenticate(username, password);
    }

    @Override
    public Optional<AccountView> findAccount(String username) {
        return accounts.findById(username).map(account -> new AccountView(account.username(), account.displayName()));
    }

    private AccountView authenticate(String username, String password) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        return findAccount(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Account unavailable"));
    }

    private static String normalize(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
}
