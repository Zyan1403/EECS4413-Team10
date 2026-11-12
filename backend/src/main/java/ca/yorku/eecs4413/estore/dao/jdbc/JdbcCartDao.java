package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.CartDao;
import ca.yorku.eecs4413.estore.model.CartItem;

/** {@link CartDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcCartDao implements CartDao {

    private static final String FIND_BY_USER = """
            SELECT user_id, item_id, quantity, added_at
            FROM cart_items
            WHERE user_id = ?
            ORDER BY added_at, item_id
            """;

    private static final String SET_QUANTITY = """
            INSERT INTO cart_items (user_id, item_id, quantity)
            VALUES (?, ?, ?)
            ON CONFLICT (user_id, item_id) DO UPDATE SET quantity = EXCLUDED.quantity
            """;

    private static final String ADD_QUANTITY = """
            INSERT INTO cart_items (user_id, item_id, quantity)
            VALUES (?, ?, ?)
            ON CONFLICT (user_id, item_id) DO UPDATE SET quantity = cart_items.quantity + EXCLUDED.quantity
            """;

    private static final String REMOVE = "DELETE FROM cart_items WHERE user_id = ? AND item_id = ?";

    private static final String CLEAR = "DELETE FROM cart_items WHERE user_id = ?";

    private static final RowMapper<CartItem> CART_ROW_MAPPER = (rs, rowNum) -> new CartItem(
            rs.getLong("user_id"),
            rs.getLong("item_id"),
            rs.getInt("quantity"),
            Rows.instant(rs, "added_at"));

    private final JdbcTemplate jdbc;

    public JdbcCartDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CartItem> findByUserId(long userId) {
        return jdbc.query(FIND_BY_USER, CART_ROW_MAPPER, userId);
    }

    @Override
    public void setQuantity(long userId, long itemId, int quantity) {
        jdbc.update(SET_QUANTITY, userId, itemId, quantity);
    }

    @Override
    public void addQuantity(long userId, long itemId, int quantity) {
        jdbc.update(ADD_QUANTITY, userId, itemId, quantity);
    }

    @Override
    public boolean remove(long userId, long itemId) {
        return jdbc.update(REMOVE, userId, itemId) > 0;
    }

    @Override
    public int clear(long userId) {
        return jdbc.update(CLEAR, userId);
    }
}
