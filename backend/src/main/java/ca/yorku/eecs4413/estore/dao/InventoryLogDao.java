package ca.yorku.eecs4413.estore.dao;

import java.util.List;

import ca.yorku.eecs4413.estore.model.InventoryLogEntry;

/**
 * Data access for the {@code inventory_log} table. Every stock change is logged in the same
 * transaction as the {@link ItemDao#adjustQuantity} call that made it.
 */
public interface InventoryLogDao {

    /** Saves a log entry; {@code id} and {@code createdAt} of the argument are ignored. */
    long insert(InventoryLogEntry entry);

    /** The stock history of one item, newest first. */
    List<InventoryLogEntry> findByItemId(long itemId, int limit, int offset);

    /** How many entries an item has, for paging. */
    long countByItemId(long itemId);
}
