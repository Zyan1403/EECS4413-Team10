package ca.yorku.eecs4413.estore.service;

/** The payment service refused the card (HTTP 402). The message is fixed by the API contract. */
public class PaymentDeniedException extends RuntimeException {

    public static final String MESSAGE = "Credit Card Authorization Failed.";

    public PaymentDeniedException() {
        super(MESSAGE);
    }
}
