package ca.yorku.eecs4413.estore.service;

import java.math.BigDecimal;

import ca.yorku.eecs4413.estore.model.Item;

/**
 * One product in a cart, with the product's current catalog details, so the price and stock
 * shown are always live rather than copied when the product was added.
 *
 * @param quantity how many the shopper wants; can be more than {@code item.quantity()} if
 *                 stock dropped after it was added
 */
public record CartLine(Item item, int quantity) {

    /** Unit price × quantity. */
    public BigDecimal lineTotal() {
        return item.price().multiply(BigDecimal.valueOf(quantity));
    }

    /** False if stock has dropped below the quantity wanted; checkout would reject it (C29). */
    public boolean enoughStock() {
        return quantity <= item.quantity();
    }
}
