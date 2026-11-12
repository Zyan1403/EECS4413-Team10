package ca.yorku.eecs4413.estore.service;

/**
 * The caller is not signed in or the credentials are wrong (HTTP 401).
 * Code is {@code UNAUTHORIZED} or {@code INVALID_CREDENTIALS}.
 */
public class UnauthorizedException extends RuntimeException {

    private final String code;

    public UnauthorizedException(String message) {
        this("UNAUTHORIZED", message);
    }

    public UnauthorizedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
