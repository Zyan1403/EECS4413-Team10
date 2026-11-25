package ca.yorku.eecs4413.estore.service;

/**
 * The payment service declined the card (HTTP 402, code {@code PAYMENT_DENIED}). The message is
 * the exact wording the spec requires (C43). Nothing is saved and the cart is kept, so the
 * customer can enter payment details again or quit (C44).
 */
public class PaymentDeniedException extends RuntimeException {

    public static final String MESSAGE = "Credit Card Authorization Failed.";

    public PaymentDeniedException() {
        super(MESSAGE);
    }
}
