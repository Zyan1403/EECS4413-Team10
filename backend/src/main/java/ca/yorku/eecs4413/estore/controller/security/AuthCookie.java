package ca.yorku.eecs4413.estore.controller.security;

import java.time.Duration;

import org.springframework.http.ResponseCookie;

/**
 * The {@code AUTH_TOKEN} cookie that carries the login token. httpOnly, so page scripts
 * can't read it, and SameSite=Strict, so other sites can't make the browser send it.
 */
public final class AuthCookie {

    public static final String NAME = "AUTH_TOKEN";

    private AuthCookie() {
    }

    /**
     * @param secure true to send it over HTTPS only (the cloud profile); false for
     *               http://localhost in development
     */
    public static ResponseCookie create(String token, Duration validFor, boolean secure) {
        return base(token, secure).maxAge(validFor).build();
    }

    /** An empty cookie that has already expired, so the browser deletes the real one. */
    public static ResponseCookie clear(boolean secure) {
        return base("", secure).maxAge(Duration.ZERO).build();
    }

    private static ResponseCookie.ResponseCookieBuilder base(String value, boolean secure) {
        return ResponseCookie.from(NAME, value).httpOnly(true).secure(secure).sameSite("Strict").path("/");
    }
}
