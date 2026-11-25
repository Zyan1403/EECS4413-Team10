package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;

import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;

/** The ItemSummary shape from the API contract: one product in a catalog list. */
public record ItemSummaryResponse(
        long id,
        String sku,
        String name,
        String brand,
        String model,
        CategoryRef category,
        BigDecimal price,
        int quantity,
        String imageUrl) {

    /** The category a product belongs to: {@code { "id": 1, "slug": "guitars", "name": "Guitars" }}. */
    public record CategoryRef(long id, String slug, String name) {

        public static CategoryRef from(Category c) {
            return new CategoryRef(c.id(), c.slug(), c.name());
        }
    }

    public static ItemSummaryResponse from(Item i) {
        return new ItemSummaryResponse(i.id(), i.sku(), i.name(), i.brand(), i.model(),
                CategoryRef.from(i.category()), i.price(), i.quantity(), i.imageUrl());
    }
}
