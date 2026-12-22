package vn.thiep_tet_cung_vanh.account.service;

public class RegistrationException extends RuntimeException {
    public enum Reason { INVALID_INPUT, USERNAME_TAKEN }

    private final Reason reason;

    public RegistrationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
