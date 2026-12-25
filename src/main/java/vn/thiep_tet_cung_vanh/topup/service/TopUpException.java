package vn.thiep_tet_cung_vanh.topup.service;

public class TopUpException extends RuntimeException {
    public enum Kind { INVALID_INPUT, NOT_FOUND, CONFLICT, RATE_LIMITED, UNAVAILABLE }

    private final Kind kind;

    public TopUpException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() { return kind; }
}
