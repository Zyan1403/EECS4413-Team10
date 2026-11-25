package ca.yorku.eecs4413.estore.service;

/**
 * The payment service could not be reached or answered with an error (HTTP 503, code
 * {@code PAYMENT_UNAVAILABLE}). The order is not placed and the cart is kept.
 */
public class PaymentUnavailableException extends RuntimeException {

    public PaymentUnavailableException() {
        super("Payment could not be processed right now. Your order was not placed; please try again.");
    }
}
