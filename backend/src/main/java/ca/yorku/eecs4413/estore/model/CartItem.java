package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * One product in a signed-in user's cart. Mirrors one row of the {@code cart_items} table,
 * which is keyed by ({@code userId}, {@code itemId}).
 *
 * @param quantity at least 1
 */
public record CartItem(
        long userId,
        long itemId,
        int quantity,
        Instant addedAt) {
}
