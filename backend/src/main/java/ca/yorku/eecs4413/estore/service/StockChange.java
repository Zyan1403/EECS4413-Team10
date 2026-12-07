package ca.yorku.eecs4413.estore.service;

import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.User;

/**
 * One line of an item's inventory history: the log entry, plus the admin who made the change.
 *
 * @param changedBy null for sales, seed data, or if that admin's account no longer exists
 */
public record StockChange(InventoryLogEntry entry, User changedBy) {
}
