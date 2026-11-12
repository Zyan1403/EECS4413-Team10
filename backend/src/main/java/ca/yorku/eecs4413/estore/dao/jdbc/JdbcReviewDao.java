package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.ReviewDao;
import ca.yorku.eecs4413.estore.model.Review;

/** {@link ReviewDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcReviewDao implements ReviewDao {

    private static final String SELECT_REVIEW = """
            SELECT id, item_id, user_id, rating, title, body, created_at
            FROM reviews
            """;

    private static final String INSERT = """
            INSERT INTO reviews (item_id, user_id, rating, title, body)
            VALUES (?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String FIND_BY_ITEM = SELECT_REVIEW + "WHERE item_id = ? ORDER BY created_at DESC, id DESC";

    private static final String FIND_BY_ITEM_AND_USER = SELECT_REVIEW + "WHERE item_id = ? AND user_id = ?";

    private static final RowMapper<Review> REVIEW_ROW_MAPPER = (rs, rowNum) -> new Review(
            rs.getLong("id"),
            rs.getLong("item_id"),
            rs.getLong("user_id"),
            rs.getInt("rating"),
            rs.getString("title"),
            rs.getString("body"),
            Rows.instant(rs, "created_at"));

    private final JdbcTemplate jdbc;

    public JdbcReviewDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(Review r) {
        Long id = jdbc.queryForObject(INSERT, Long.class, r.itemId(), r.userId(), r.rating(), r.title(), r.body());
        return id;
    }

    @Override
    public List<Review> findByItemId(long itemId) {
        return jdbc.query(FIND_BY_ITEM, REVIEW_ROW_MAPPER, itemId);
    }

    @Override
    public Optional<Review> findByItemAndUser(long itemId, long userId) {
        return jdbc.query(FIND_BY_ITEM_AND_USER, REVIEW_ROW_MAPPER, itemId, userId).stream().findFirst();
    }
}
