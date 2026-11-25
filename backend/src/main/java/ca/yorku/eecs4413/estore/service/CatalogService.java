package ca.yorku.eecs4413.estore.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.ItemSearch;

/** Catalog component: browsing, filtering and searching products, and product details. */
@Service
public class CatalogService {

    /** Longest search text accepted, so a huge query can't make a huge SQL statement. */
    static final int MAX_QUERY_LENGTH = 100;

    private final ItemDao itemDao;

    public CatalogService(ItemDao itemDao) {
        this.itemDao = itemDao;
    }

    /**
     * One page of the catalog, filtered (C09, C11–C14, C21). Every filter is optional: null or
     * blank means "any". Results are ordered by name.
     *
     * @param category a section's slug, e.g. {@code guitars}, in any case; includes its subcategories
     * @param brand    exact brand, ignoring case
     * @param model    exact model, ignoring case
     * @param query    keywords; each word must appear in the name, description, brand, model
     *                 or category name
     * @throws BadRequestException if the query is too long or the paging parameters are out of range
     */
    public PageResult<Item> searchItems(String category, String brand, String model, String query, int page, int size) {
        int offset = PageResult.checkParameters(page, size);
        if (query != null && query.length() > MAX_QUERY_LENGTH) {
            throw new BadRequestException("q: must be at most " + MAX_QUERY_LENGTH + " characters",
                    List.of(new FieldProblem("q", "must be at most " + MAX_QUERY_LENGTH + " characters")));
        }
        // Slugs are stored in lower case, so ?category=Guitars works too.
        String slug = trimToNull(category) == null ? null : category.trim().toLowerCase(Locale.ROOT);
        ItemSearch search = new ItemSearch(slug, trimToNull(brand), trimToNull(model), keywords(query));
        return new PageResult<>(itemDao.search(search, size, offset), page, size, itemDao.count(search));
    }

    /**
     * One product for its detail page, including the quantity in stock. Hidden items get the
     * same 404 as missing ones, so the response does not reveal that they exist.
     *
     * @throws NotFoundException if no item has this id, or it is hidden from the catalog
     */
    public Item getItem(long id) {
        return itemDao.findActiveById(id)
                .orElseThrow(() -> new NotFoundException("Item " + id + " not found"));
    }

    /** {@code "  fender   bass "} becomes {@code ["fender", "bass"]}; null or blank gives no words. */
    static List<String> keywords(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return Arrays.asList(query.trim().split("\\s+"));
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
