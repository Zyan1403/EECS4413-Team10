package ca.yorku.eecs4413.estore.model;

import java.math.BigDecimal;

/**
 * A product in the catalog, for example a guitar or an amp. Mirrors one row of the
 * {@code items} table, with its category filled in.
 *
 * @param category the section (or subcategory) it belongs to, e.g. Guitars or Amps
 * @param model    may be null
 * @param quantity units in stock; shown on the product page
 * @param imageUrl path under {@code /images}, named by SKU
 */
public record Item(
        Long id,
        String sku,
        String name,
        String description,
        Category category,
        String brand,
        String model,
        BigDecimal price,
        int quantity,
        String imageUrl) {
}
