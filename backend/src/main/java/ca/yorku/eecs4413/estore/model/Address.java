package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * A saved shipping or billing address. Mirrors one row of the {@code addresses} table.
 *
 * @param id        null before the address is saved
 * @param kind      {@code SHIPPING} or {@code BILLING}
 * @param isDefault true for the one address of this kind that checkout pre-loads
 * @param createdAt null before the address is saved
 */
public record Address(
        Long id,
        long userId,
        String kind,
        String fullName,
        String street,
        String city,
        String province,
        String country,
        String postalCode,
        String phone,
        boolean isDefault,
        Instant createdAt) {
}
