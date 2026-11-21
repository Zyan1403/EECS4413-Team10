package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.service.CardDetails;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * CardInput from the API contract. The format is checked here; that the card has not
 * expired is checked by the service, which knows today's date.
 */
public record CardInput(
        @NotBlank @Size(max = 200) String cardHolder,
        @NotBlank @Pattern(regexp = "\\d( ?\\d){12,18}", message = "must be 13 to 19 digits") String cardNumber,
        @NotBlank @Pattern(regexp = "(0[1-9]|1[0-2])/\\d{2}", message = "must be MM/YY") String expiry,
        @Pattern(regexp = "\\d{3,4}", message = "must be 3 or 4 digits") String cvv) {

    public CardDetails toDetails() {
        return new CardDetails(cardHolder, cardNumber, expiry, cvv);
    }

    /** Never print the card number or CVV, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "CardInput[cardHolder=" + cardHolder + ", cardNumber=****, expiry=" + expiry + ", cvv=***]";
    }
}
