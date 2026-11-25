package ca.yorku.eecs4413.estore.service;

import java.util.List;

import ca.yorku.eecs4413.estore.model.Category;

/**
 * A category with how many catalog items it has, for menus and the shop-floor tooltips.
 *
 * @param itemCount   items shown in the catalog (hidden ones left out, sold-out ones counted);
 *                    for a section, this includes the items in its subcategories, matching
 *                    what {@code /api/items?category=<slug>} lists
 * @param subcategories empty for a subcategory, and for a section without any
 */
public record CategorySummary(Category category, int itemCount, List<CategorySummary> subcategories) {

    public CategorySummary {
        subcategories = List.copyOf(subcategories);
    }
}
