package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * A customer's star rating and review of an item. Mirrors one row of the {@code reviews}
 * table; each customer can review an item once.
 *
 * @param id        null before the review is saved
 * @param rating    1 to 5
 * @param title     optional
 * @param body      optional
 * @param createdAt null before the review is saved
 */
public record Review(
        Long id,
        long itemId,
        long userId,
        int rating,
        String title,
        String body,
        Instant createdAt) {
}
