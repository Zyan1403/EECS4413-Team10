package ca.yorku.eecs4413.estore.model;

import java.util.List;

/**
 * What to look for in the catalog. Every part is optional (null or empty means "any"), and
 * the parts combine with AND.
 *
 * @param categorySlug a section's or subcategory's slug; a section includes its subcategories
 * @param brand        exact brand, ignoring case
 * @param model        exact model, ignoring case
 * @param keywords     each word must appear somewhere in the name, description, brand, model
 *                     or category name, ignoring case
 */
public record ItemSearch(String categorySlug, String brand, String model, List<String> keywords) {

    public ItemSearch {
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
    }

    /** No filters: every item shown in the catalog. */
    public static ItemSearch everything() {
        return new ItemSearch(null, null, null, List.of());
    }
}
