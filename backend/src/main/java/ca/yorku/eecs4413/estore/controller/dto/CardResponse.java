package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.model.PaymentMethod;

/**
 * A saved card as the profile shows it: never the full number.
 *
 * @param expiry {@code MM/YY}
 */
public record CardResponse(String cardHolder, String cardBrand, String last4, String expiry) {

    /** A saved card, or null if there is none. */
    public static CardResponse from(PaymentMethod c) {
        if (c == null) {
            return null;
        }
        String expiry = String.format("%02d/%02d", c.expMonth(), c.expYear() % 100);
        return new CardResponse(c.cardHolder(), c.cardBrand(), c.cardLast4(), expiry);
    }
}
