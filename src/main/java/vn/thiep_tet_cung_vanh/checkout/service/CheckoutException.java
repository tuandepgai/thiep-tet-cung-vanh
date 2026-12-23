package vn.thiep_tet_cung_vanh.checkout.service;

public class CheckoutException extends RuntimeException {
    public enum Kind { INVALID_INPUT, CONFLICT, UNAVAILABLE }
    private final Kind kind;

    public CheckoutException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() { return kind; }
}
