package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;

import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.service.CategorySummary;

/**
 * One store section (or subcategory) with its item count, e.g.
 * {@code { "id": 1, "slug": "guitars", "name": "Guitars", "itemCount": 6, "subcategories": [] }}.
 * The slug is what {@code /api/items?category=} and the shop-floor hotspots use.
 */
public record CategoryResponse(long id, String slug, String name, int itemCount,
        List<CategoryResponse> subcategories) {

    public static CategoryResponse from(CategorySummary summary) {
        Category c = summary.category();
        return new CategoryResponse(c.id(), c.slug(), c.name(), summary.itemCount(),
                summary.subcategories().stream().map(CategoryResponse::from).toList());
    }
}
