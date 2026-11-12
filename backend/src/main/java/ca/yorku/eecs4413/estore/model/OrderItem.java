package ca.yorku.eecs4413.estore.model;

import java.math.BigDecimal;

/**
 * One product line of an order. Mirrors one row of the {@code order_items} table. The name and
 * unit price are copied at purchase time, so later price changes or renames don't rewrite
 * past orders.
 *
 * @param id null before the line is saved
 */
public record OrderItem(
        Long id,
        long orderId,
        long itemId,
        String itemName,
        BigDecimal unitPrice,
        int quantity) {
}
