package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * One change to an item's stock. Mirrors one row of the {@code inventory_log} table.
 *
 * @param id            null before the entry is saved
 * @param change        positive adds stock, negative removes it, never 0
 * @param quantityAfter the stock level after this change
 * @param reason        {@code INITIAL}, {@code RESTOCK}, {@code ADJUSTMENT} or {@code SALE}
 * @param orderId       the order that caused a {@code SALE}, otherwise null
 * @param changedBy     the admin who made the change, if any
 * @param createdAt     null before the entry is saved
 */
public record InventoryLogEntry(
        Long id,
        long itemId,
        int change,
        int quantityAfter,
        String reason,
        Long orderId,
        Long changedBy,
        String note,
        Instant createdAt) {
}
