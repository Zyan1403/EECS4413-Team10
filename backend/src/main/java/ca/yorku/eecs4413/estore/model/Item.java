package ca.yorku.eecs4413.estore.model;

import java.math.BigDecimal;

/**
 * A product in the catalog, for example a guitar or an amp. Mirrors one row of the
 * {@code items} table.
 *
 * @param category store section, e.g. "Guitars" or "Amps &amp; Pedals"
 * @param quantity units in stock; shown on the product page
 * @param imageUrl path under {@code /images}, named by SKU
 */
public record Item(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        String brand,
        String model,
        BigDecimal price,
        int quantity,
        String imageUrl) {
}
