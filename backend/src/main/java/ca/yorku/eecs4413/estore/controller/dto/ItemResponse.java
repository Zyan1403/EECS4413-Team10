package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;

import ca.yorku.eecs4413.estore.controller.dto.ItemSummaryResponse.CategoryRef;
import ca.yorku.eecs4413.estore.model.Item;

/**
 * The Item shape from the API contract, for the product page: every ItemSummary field plus
 * the description. {@code quantity} is the live stock level (C20).
 */
public record ItemResponse(
        long id,
        String sku,
        String name,
        String description,
        String brand,
        String model,
        CategoryRef category,
        BigDecimal price,
        int quantity,
        String imageUrl) {

    public static ItemResponse from(Item i) {
        return new ItemResponse(i.id(), i.sku(), i.name(), i.description(), i.brand(), i.model(),
                CategoryRef.from(i.category()), i.price(), i.quantity(), i.imageUrl());
    }
}
