package ca.yorku.eecs4413.payment;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * What the store sends to charge a card. The card number and CVV are secrets: {@link #toString}
 * hides them, and nothing in this service stores or logs them.
 */
public record AuthorizeRequest(
        @NotBlank String cardHolder,
        @NotBlank @Pattern(regexp = "^(?:\\d ?){13,19}$", message = "must be 13-19 digits") String cardNumber,
        @NotBlank @Pattern(regexp = "^(0[1-9]|1[0-2])/\\d{2}$", message = "must be MM/YY") String expiry,
        @NotBlank @Pattern(regexp = "^\\d{3,4}$", message = "must be 3 or 4 digits") String cvv,
        @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01") BigDecimal amount) {

    @Override
    public String toString() {
        return "AuthorizeRequest[cardHolder=" + cardHolder + ", amount=" + amount + ", card=****]";
    }
}
