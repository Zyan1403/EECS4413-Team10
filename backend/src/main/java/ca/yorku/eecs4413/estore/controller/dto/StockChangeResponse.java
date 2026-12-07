package ca.yorku.eecs4413.estore.controller.dto;

import java.time.Instant;

import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.StockChange;

/**
 * One line of an item's inventory history.
 *
 * @param change    positive adds stock, negative removes it
 * @param reason    {@code INITIAL}, {@code RESTOCK}, {@code ADJUSTMENT} or {@code SALE}
 * @param orderId   the order behind a {@code SALE}, otherwise null
 * @param changedBy the admin who made the change, or null (sales, seed data, deleted admin)
 */
public record StockChangeResponse(
        long id,
        Instant createdAt,
        int change,
        int quantityAfter,
        String reason,
        Long orderId,
        Admin changedBy,
        String note) {

    /** Who made a change. Never includes the password hash. */
    public record Admin(long id, String firstName, String lastName, String email) {

        static Admin from(User u) {
            return u == null ? null : new Admin(u.id(), u.firstName(), u.lastName(), u.email());
        }
    }

    public static StockChangeResponse from(StockChange c) {
        InventoryLogEntry e = c.entry();
        return new StockChangeResponse(e.id(), e.createdAt(), e.change(), e.quantityAfter(), e.reason(),
                e.orderId(), Admin.from(c.changedBy()), e.note());
    }
}
