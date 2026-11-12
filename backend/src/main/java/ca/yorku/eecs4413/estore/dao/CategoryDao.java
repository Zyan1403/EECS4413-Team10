package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Category;

/** Data access for the {@code categories} table (read-only: categories come from the seed). */
public interface CategoryDao {

    /** Every section and subcategory, in display order; the service builds the tree. */
    List<Category> findAll();

    Optional<Category> findById(long id);

    Optional<Category> findBySlug(String slug);
}
