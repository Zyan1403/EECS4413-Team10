package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * One product on a user's wish list. Mirrors one row of the {@code wishlist_items} table,
 * which is keyed by ({@code userId}, {@code itemId}).
 */
public record WishlistItem(
        long userId,
        long itemId,
        Instant addedAt) {
}
