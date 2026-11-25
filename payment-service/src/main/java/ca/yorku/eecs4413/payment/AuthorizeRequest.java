package ca.yorku.eecs4413.payment;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * What the store sends to charge a card. Either a typed card ({@code cardNumber}, {@code expiry},
 * {@code cvv}) or a saved card ({@code token}, like {@code tok_9f2c...}; any non-blank value is accepted); both kinds are answered
 * and counted the same way. The card number, CVV and token are secrets: {@link #toString} hides
 * them, and nothing in this service stores or logs them.
 */
@ValidAuthorizeRequest
public record AuthorizeRequest(
        @NotBlank String cardHolder,
        @Pattern(regexp = "^(?:\\d ?){13,19}$", message = "must be 13-19 digits") String cardNumber,
        @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "must be MM/YY") String expiry,
        @Pattern(regexp = "^\\d{3,4}$", message = "must be 3 or 4 digits") String cvv,
        String token,
        @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01") BigDecimal amount) {

    /** True when this is a saved-card payment. */
    boolean usesToken() {
        return token != null && !token.isBlank();
    }

    @Override
    public String toString() {
        return "AuthorizeRequest[cardHolder=" + cardHolder + ", amount=" + amount + ", card=****]";
    }
}
