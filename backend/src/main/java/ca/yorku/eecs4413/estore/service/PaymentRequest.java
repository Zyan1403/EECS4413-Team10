package ca.yorku.eecs4413.estore.service;

import java.math.BigDecimal;

/**
 * One charge to send to the payment service: either a typed card (number, expiry, CVV) or a
 * saved card's token. The card number and CVV only pass through memory and are never stored.
 *
 * @param cardNumber digits only; null when charging a saved card
 * @param expiry     {@code MM/YY}; null when charging a saved card
 * @param token      the saved card's token; null when charging a typed card
 */
public record PaymentRequest(String cardHolder, String cardNumber, String expiry, String cvv, String token,
        BigDecimal amount) {

    /** A card typed in at checkout. */
    public static PaymentRequest typedCard(String cardHolder, String cardNumber, String expiry, String cvv,
            BigDecimal amount) {
        return new PaymentRequest(cardHolder, cardNumber.replace(" ", ""), expiry, cvv, null, amount);
    }

    /** The customer's saved card, charged by the token the payment service issued for it. */
    public static PaymentRequest savedCard(String cardHolder, String token, BigDecimal amount) {
        return new PaymentRequest(cardHolder, null, null, null, token, amount);
    }

    public boolean usesToken() {
        return token != null;
    }

    /** Never print the card number, CVV or token, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "PaymentRequest[cardHolder=" + cardHolder + ", " + (usesToken() ? "savedCard" : "typedCard")
                + ", amount=" + amount + "]";
    }
}
