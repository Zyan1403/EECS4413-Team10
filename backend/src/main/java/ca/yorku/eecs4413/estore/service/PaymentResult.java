package ca.yorku.eecs4413.estore.service;

/**
 * The payment service's answer.
 *
 * @param reference the approval id, e.g. {@code PAY-7F3A9C21}; null when denied
 */
public record PaymentResult(boolean approved, String reference) {

    public static PaymentResult approved(String reference) {
        return new PaymentResult(true, reference);
    }

    public static PaymentResult denied() {
        return new PaymentResult(false, null);
    }
}
