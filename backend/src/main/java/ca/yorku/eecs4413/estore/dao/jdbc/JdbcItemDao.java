package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Bestseller;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.ItemSearch;
import ca.yorku.eecs4413.estore.model.ItemSort;
import ca.yorku.eecs4413.estore.model.NewItem;

/** {@link ItemDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
public class JdbcItemDao implements ItemDao {

    /** Each item with its category, and the category's parent section (for subcategories). */
    private static final String FROM_ITEMS = """
            FROM items i
            JOIN categories c ON c.id = i.category_id
            LEFT JOIN categories parent ON parent.id = c.parent_id
            """;

    private static final String ITEM_COLUMNS = """
            i.id, i.sku, i.name, i.description, i.brand, i.model, i.price, i.quantity, i.image_url,
                   c.id AS category_id, c.parent_id AS category_parent_id, c.name AS category_name,
                   c.slug AS category_slug, c.sort_order AS category_sort_order
            """;

    private static final String SELECT_ITEM = "SELECT " + ITEM_COLUMNS + FROM_ITEMS;

    /**
     * Units sold per item, counting paid orders only (a denied or cancelled order sold nothing).
     * Items that never sold get 0, so they still come back, after every item that did.
     */
    private static final String FIND_BESTSELLERS = "SELECT " + ITEM_COLUMNS
            + ", coalesce(sold.units, 0) AS units_sold " + FROM_ITEMS + """
            LEFT JOIN (SELECT oi.item_id, SUM(oi.quantity) AS units
                       FROM order_items oi
                       JOIN orders o ON o.id = oi.order_id
                       WHERE o.status = 'PAID'
                       GROUP BY oi.item_id) sold ON sold.item_id = i.id
            WHERE i.active AND i.quantity > 0
            ORDER BY units_sold DESC, i.created_at DESC, i.id DESC
            LIMIT ?
            """;

    /** The text a keyword is looked for in. {@code model} may be NULL, so it is coalesced. */
    private static final String SEARCHABLE_TEXT =
            "(i.name || ' ' || i.description || ' ' || i.brand || ' ' || coalesce(i.model, '') || ' ' || c.name)";


    private static final String FIND_ALL = SELECT_ITEM + "WHERE i.active ORDER BY i.id";

    private static final String FIND_BY_ID = SELECT_ITEM + "WHERE i.id = ?";

    private static final String FIND_ACTIVE_BY_ID = SELECT_ITEM + "WHERE i.id = ? AND i.active";

    private static final String FIND_BY_SKU = SELECT_ITEM + "WHERE i.sku = ?";

    private static final String INSERT = """
            INSERT INTO items (sku, name, description, category_id, brand, model, price, quantity, image_url)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    /** One statement, so the stock check and the change cannot be split by another shopper. */
    private static final String ADJUST_QUANTITY = """
            UPDATE items SET quantity = quantity + ?, updated_at = now()
            WHERE id = ? AND quantity + ? >= 0
            RETURNING quantity
            """;

    private static final String SET_ACTIVE = "UPDATE items SET active = ?, updated_at = now() WHERE id = ?";

    /** Converts one result-set row into an {@link Item}. */
    private static final RowMapper<Item> ITEM_ROW_MAPPER = (rs, rowNum) -> new Item(
            rs.getLong("id"),
            rs.getString("sku"),
            rs.getString("name"),
            rs.getString("description"),
            new Category(
                    rs.getLong("category_id"),
                    Rows.longOrNull(rs, "category_parent_id"),
                    rs.getString("category_name"),
                    rs.getString("category_slug"),
                    rs.getInt("category_sort_order")),
            rs.getString("brand"),
            rs.getString("model"),
            rs.getBigDecimal("price"),
            rs.getInt("quantity"),
            rs.getString("image_url"));

    private final JdbcTemplate jdbc;

    public JdbcItemDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Item> findAll() {
        return jdbc.query(FIND_ALL, ITEM_ROW_MAPPER);
    }

    @Override
    public List<Item> search(ItemSearch search, ItemSort sort, int limit, int offset) {
        Where where = where(search);
        List<Object> params = new ArrayList<>(where.params());
        params.add(limit);
        params.add(offset);
        return jdbc.query(SELECT_ITEM + where.sql() + orderBy(sort) + " LIMIT ? OFFSET ?",
                ITEM_ROW_MAPPER, params.toArray());
    }

    @Override
    public List<Bestseller> findBestsellers(int limit) {
        return jdbc.query(FIND_BESTSELLERS,
                (rs, rowNum) -> new Bestseller(ITEM_ROW_MAPPER.mapRow(rs, rowNum), rs.getInt("units_sold")), limit);
    }

    @Override
    public long count(ItemSearch search) {
        Where where = where(search);
        Long total = jdbc.queryForObject("SELECT COUNT(*) " + FROM_ITEMS + where.sql(), Long.class,
                where.params().toArray());
        return total;
    }

    /**
     * The fixed ORDER BY clause for each sort: the whitelist that keeps user input out of
     * {@code ORDER BY} (which can't use a {@code ?} placeholder). Names are compared in lower case
     * so "Korg minilogue" sorts with the K's whatever the database collation. Every order ends
     * with the id, so equal prices or names always come back in the same order across pages.
     */
    static String orderBy(ItemSort sort) {
        return switch (sort) {
            case NAME_ASC -> " ORDER BY lower(i.name), i.id";
            case NAME_DESC -> " ORDER BY lower(i.name) DESC, i.id";
            case PRICE_ASC -> " ORDER BY i.price, lower(i.name), i.id";
            case PRICE_DESC -> " ORDER BY i.price DESC, lower(i.name), i.id";
        };
    }

    @Override
    public List<String> findBrands(ItemSearch search) {
        Where where = where(search);
        return jdbc.queryForList("SELECT i.brand " + FROM_ITEMS + where.sql()
                + " GROUP BY i.brand ORDER BY lower(i.brand), i.brand", String.class, where.params().toArray());
    }

    @Override
    public List<String> findModels(ItemSearch search) {
        Where where = where(search);
        return jdbc.queryForList("SELECT i.model " + FROM_ITEMS + where.sql()
                + " AND i.model IS NOT NULL GROUP BY i.model ORDER BY lower(i.model), i.model", String.class,
                where.params().toArray());
    }

    /** A WHERE clause and the values for its {@code ?} placeholders, in order. */
    record Where(String sql, List<Object> params) {
    }

    /**
     * Builds the WHERE clause for a search. The SQL is made only from the fixed fragments below;
     * every value the user typed goes in {@code params} and is bound to a {@code ?}, so it can
     * never change the query.
     */
    static Where where(ItemSearch search) {
        StringBuilder sql = new StringBuilder("WHERE i.active");
        List<Object> params = new ArrayList<>();
        if (search.categorySlug() != null) {
            // A section matches its own items and those of its subcategories.
            sql.append(" AND (c.slug = ? OR parent.slug = ?)");
            params.add(search.categorySlug());
            params.add(search.categorySlug());
        }
        if (search.brand() != null) {
            sql.append(" AND lower(i.brand) = lower(?)");
            params.add(search.brand());
        }
        if (search.model() != null) {
            sql.append(" AND lower(i.model) = lower(?)");
            params.add(search.model());
        }
        for (String keyword : search.keywords()) {
            sql.append(" AND ").append(SEARCHABLE_TEXT).append(" ILIKE ?");
            params.add(Rows.containsPattern(keyword));
        }
        return new Where(sql.toString(), params);
    }

    @Override
    public Optional<Item> findById(long id) {
        return jdbc.query(FIND_BY_ID, ITEM_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Item> findActiveById(long id) {
        return jdbc.query(FIND_ACTIVE_BY_ID, ITEM_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Item> findBySku(String sku) {
        return jdbc.query(FIND_BY_SKU, ITEM_ROW_MAPPER, sku).stream().findFirst();
    }

    @Override
    public long insert(NewItem item) {
        Long id = jdbc.queryForObject(INSERT, Long.class,
                item.sku(), item.name(), item.description(), item.categoryId(), item.brand(),
                item.model(), item.price(), item.quantity(), item.imageUrl());
        return id;
    }

    @Override
    public Optional<Integer> adjustQuantity(long itemId, int delta) {
        return jdbc.query(ADJUST_QUANTITY, (rs, rowNum) -> rs.getInt("quantity"), delta, itemId, delta)
                .stream()
                .findFirst();
    }

    @Override
    public boolean setActive(long itemId, boolean active) {
        return jdbc.update(SET_ACTIVE, active, itemId) > 0;
    }
}
