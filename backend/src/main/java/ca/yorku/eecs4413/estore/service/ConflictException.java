package ca.yorku.eecs4413.estore.service;

/**
 * The request clashes with the current state (HTTP 409). Code is {@code EMAIL_TAKEN},
 * {@code OUT_OF_STOCK}, {@code CART_EMPTY} or {@code SKU_TAKEN}.
 */
public class ConflictException extends RuntimeException {

    private final String code;

    public ConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
