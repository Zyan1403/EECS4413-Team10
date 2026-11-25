package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Category;

/** Data access for the {@code categories} table (read-only: categories come from the seed). */
public interface CategoryDao {

    /** Every section and subcategory, in display order; the service builds the tree. */
    List<Category> findAll();

    Optional<Category> findById(long id);

    Optional<Category> findBySlug(String slug);

    /**
     * How many catalog items (hidden ones left out) are filed directly under each category, by
     * category id. Sold-out items count, because they are still listed. A category with no
     * items is not in the map. Items in a subcategory are counted under the subcategory only.
     */
    Map<Long, Integer> countActiveItems();
}
