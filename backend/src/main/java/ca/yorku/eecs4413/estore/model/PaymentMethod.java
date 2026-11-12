package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * A saved card. Mirrors one row of the {@code payment_methods} table. Only the brand, the
 * last four digits and the expiry are kept: the full number and the CVV are never stored.
 *
 * @param id               null before the card is saved
 * @param cardLast4        exactly four digits
 * @param token            mock token issued by the payment service
 * @param billingAddressId optional link to a saved billing address
 * @param isDefault        true for the user's default card
 * @param createdAt        null before the card is saved
 */
public record PaymentMethod(
        Long id,
        long userId,
        String cardHolder,
        String cardBrand,
        String cardLast4,
        int expMonth,
        int expYear,
        String token,
        Long billingAddressId,
        boolean isDefault,
        Instant createdAt) {
}
