package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Item;

/** {@link ItemDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcItemDao implements ItemDao {

    private static final String SELECT_ITEM = """
            SELECT i.id, i.sku, i.name, i.description, c.name AS category, i.brand, i.model,
                   i.price, i.quantity, i.image_url
            FROM items i
            JOIN categories c ON c.id = i.category_id
            """;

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
        return jdbc.query(SELECT_ITEM + " ORDER BY i.id", ITEM_ROW_MAPPER);
    }

    @Override
    public Optional<Item> findById(long id) {
        return jdbc.query(SELECT_ITEM + " WHERE i.id = ?", ITEM_ROW_MAPPER, id)
                .stream()
                .findFirst();
    }
}
