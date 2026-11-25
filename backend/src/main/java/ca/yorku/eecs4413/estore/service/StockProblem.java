package ca.yorku.eecs4413.estore.service;

import ca.yorku.eecs4413.estore.model.Item;

/**
 * One cart line that asks for more than can be sold (C29), sent back in the error's
 * {@code details} so the page can point at the exact line.
 *
 * @param requested    how many the shopper asked for
 * @param available    how many can be bought right now (0 if sold out or no longer sold)
 * @param discontinued true if the product has been taken out of the catalog
 */
public record StockProblem(long itemId, String name, int requested, int available, boolean discontinued) {

    static StockProblem tooMany(Item item, int requested) {
        return new StockProblem(item.id(), item.name(), requested, item.quantity(), false);
    }

    /** A product the admin has hidden: it can't be bought at all. */
    static StockProblem noLongerSold(long itemId, String name, int requested) {
        return new StockProblem(itemId, name, requested, 0, true);
    }

    /** E.g. "Only 3 of Stratocaster left in stock". */
    public String describe() {
        if (discontinued) {
            return name + " is no longer available";
        }
        if (available == 0) {
            return name + " is out of stock";
        }
        return "Only " + available + " of " + name + " left in stock";
    }
}
