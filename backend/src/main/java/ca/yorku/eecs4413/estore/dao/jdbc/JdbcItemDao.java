package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.NewItem;

/** {@link ItemDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
public class JdbcItemDao implements ItemDao {

    private static final String SELECT_ITEM = """
            SELECT i.id, i.sku, i.name, i.description, c.name AS category, i.brand, i.model,
                   i.price, i.quantity, i.image_url
            FROM items i
            JOIN categories c ON c.id = i.category_id
            """;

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
            rs.getString("category"),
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
