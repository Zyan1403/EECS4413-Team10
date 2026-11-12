package ca.yorku.eecs4413.estore.model;

import java.math.BigDecimal;

/**
 * The details needed to add a product to the catalog. {@link Item} is what is read back: it
 * carries the category's name, while this carries the category's id, which is what is stored.
 *
 * @param quantity starting stock
 */
public record NewItem(
        String sku,
        String name,
        String description,
        long categoryId,
        String brand,
        String model,
        BigDecimal price,
        int quantity,
        String imageUrl) {
}
