package ca.yorku.eecs4413.estore.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Bestseller;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.ItemFacets;
import ca.yorku.eecs4413.estore.model.ItemSearch;
import ca.yorku.eecs4413.estore.model.ItemSort;

/** Catalog component: browsing, filtering and searching products, and product details. */
@Service
public class CatalogService {

    /** Longest search text accepted, so a huge query can't make a huge SQL statement. */
    static final int MAX_QUERY_LENGTH = 100;

    /** Most products the bestsellers shelf asks for at once. */
    static final int MAX_BESTSELLERS = 12;

    private final ItemDao itemDao;

    public CatalogService(ItemDao itemDao) {
        this.itemDao = itemDao;
    }

    /**
     * One page of the catalog, filtered and sorted (C09, C11–C17, C21). Every filter is
     * optional: null or blank means "any".
     *
     * @param category a section's slug, e.g. {@code guitars}, in any case; includes its subcategories
     * @param brand    exact brand, ignoring case
     * @param model    exact model, ignoring case
     * @param query    keywords; each word must appear in the name, description, brand, model
     *                 or category name
     * @param sort     {@code name_asc} (the default when null or blank), {@code name_desc},
     *                 {@code price_asc} or {@code price_desc}, in any case
     * @throws BadRequestException if the sort is unknown, the query is too long or the paging
     *                             parameters are out of range
     */
    public PageResult<Item> searchItems(String category, String brand, String model, String query, String sort,
            int page, int size) {
        ItemSort order = parseSort(sort);
        int offset = PageResult.checkParameters(page, size);
        if (query != null && query.length() > MAX_QUERY_LENGTH) {
            throw new BadRequestException("q: must be at most " + MAX_QUERY_LENGTH + " characters",
                    List.of(new FieldProblem("q", "must be at most " + MAX_QUERY_LENGTH + " characters")));
        }
        ItemSearch search = new ItemSearch(slug(category), trimToNull(brand), trimToNull(model), keywords(query));
        return new PageResult<>(itemDao.search(search, order, size, offset), page, size, itemDao.count(search));
    }

    /**
     * Reads the {@code sort} parameter.
     *
     * @throws BadRequestException (code BAD_REQUEST, as the API contract says) for an unknown value
     */
    static ItemSort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return ItemSort.NAME_ASC;
        }
        return switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "name_asc" -> ItemSort.NAME_ASC;
            case "name_desc" -> ItemSort.NAME_DESC;
            case "price_asc" -> ItemSort.PRICE_ASC;
            case "price_desc" -> ItemSort.PRICE_DESC;
            default -> throw new BadRequestException(
                    "Unknown sort. Use price_asc, price_desc, name_asc or name_desc");
        };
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

    /**
     * The shop floor's bestsellers shelf (bonus B07): up to {@code limit} products that can be
     * bought now, most units sold first. Products that never sold top the shelf up (newest first),
     * so it is full even before the first order.
     *
     * @throws BadRequestException (VALIDATION_FAILED) if limit is not between 1 and
     *                             {@link #MAX_BESTSELLERS}
     */
    public List<Bestseller> bestsellers(int limit) {
        if (limit < 1 || limit > MAX_BESTSELLERS) {
            String message = "must be between 1 and " + MAX_BESTSELLERS;
            throw new BadRequestException("limit: " + message, List.of(new FieldProblem("limit", message)));
        }
        return itemDao.findBestsellers(limit);
    }

    /**
     * The options for the filter menus (C12, C13). Brands are those in the category; models are
     * those in the category and, if one is chosen, the brand, so the model menu only offers
     * models that will match. Both are optional: null or blank means "any".
     */
    public ItemFacets facets(String category, String brand) {
        String slug = slug(category);
        List<String> brands = itemDao.findBrands(new ItemSearch(slug, null, null, List.of()));
        List<String> models = itemDao.findModels(new ItemSearch(slug, trimToNull(brand), null, List.of()));
        return new ItemFacets(brands, models);
    }

    /** A category slug in lower case, as stored, so {@code ?category=Guitars} works too; null if blank. */
    private static String slug(String category) {
        String trimmed = trimToNull(category);
        return trimmed == null ? null : trimmed.toLowerCase(Locale.ROOT);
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
