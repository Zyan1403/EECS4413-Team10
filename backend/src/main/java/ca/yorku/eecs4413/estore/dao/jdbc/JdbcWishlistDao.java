package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.WishlistDao;
import ca.yorku.eecs4413.estore.model.WishlistItem;

/** {@link WishlistDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcWishlistDao implements WishlistDao {

    private static final String FIND_BY_USER = """
            SELECT user_id, item_id, added_at
            FROM wishlist_items
            WHERE user_id = ?
            ORDER BY added_at DESC, item_id
            """;

    private static final String ADD = """
            INSERT INTO wishlist_items (user_id, item_id)
            VALUES (?, ?)
            ON CONFLICT (user_id, item_id) DO NOTHING
            """;

    private static final String REMOVE = "DELETE FROM wishlist_items WHERE user_id = ? AND item_id = ?";

    private static final RowMapper<WishlistItem> WISHLIST_ROW_MAPPER = (rs, rowNum) -> new WishlistItem(
            rs.getLong("user_id"),
            rs.getLong("item_id"),
            Rows.instant(rs, "added_at"));

    private final JdbcTemplate jdbc;

    public JdbcWishlistDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<WishlistItem> findByUserId(long userId) {
        return jdbc.query(FIND_BY_USER, WISHLIST_ROW_MAPPER, userId);
    }

    @Override
    public boolean add(long userId, long itemId) {
        return jdbc.update(ADD, userId, itemId) > 0;
    }

    @Override
    public boolean remove(long userId, long itemId) {
        return jdbc.update(REMOVE, userId, itemId) > 0;
    }
}
