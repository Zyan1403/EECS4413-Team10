package ca.yorku.eecs4413.estore.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One completed checkout. Mirrors one row of the {@code orders} table. The shipping address
 * and the card's brand and last four digits are copies, so the order still shows what was
 * used after the customer edits or deletes their saved ones.
 *
 * @param id        null before the order is saved
 * @param status    {@code PAID}, {@code PAYMENT_DENIED} or {@code CANCELLED}
 * @param total     must equal subtotal + tax + shipping cost (the database checks this)
 * @param createdAt null before the order is saved
 */
public record Order(
        Long id,
        long userId,
        String status,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal shippingCost,
        BigDecimal total,
        String shipFullName,
        String shipStreet,
        String shipCity,
        String shipProvince,
        String shipCountry,
        String shipPostalCode,
        String shipPhone,
        String cardBrand,
        String cardLast4,
        String paymentReference,
        Instant createdAt) {
}
