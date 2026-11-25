package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import ca.yorku.eecs4413.estore.dao.CategoryDao;
import ca.yorku.eecs4413.estore.model.Category;

/** {@link CategoryDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
public class JdbcCategoryDao implements CategoryDao {

    private static final String SELECT_CATEGORY = """
            SELECT id, parent_id, name, slug, sort_order
            FROM categories
            """;

    private static final String FIND_ALL = SELECT_CATEGORY + "ORDER BY sort_order, id";

    private static final String FIND_BY_ID = SELECT_CATEGORY + "WHERE id = ?";

    private static final String FIND_BY_SLUG = SELECT_CATEGORY + "WHERE slug = ?";

    private static final String COUNT_ACTIVE_ITEMS = """
            SELECT category_id, COUNT(*) AS item_count
            FROM items
            WHERE active
            GROUP BY category_id
            """;

    private static final RowMapper<Category> CATEGORY_ROW_MAPPER = (rs, rowNum) -> new Category(
            rs.getLong("id"),
            Rows.longOrNull(rs, "parent_id"),
            rs.getString("name"),
            rs.getString("slug"),
            rs.getInt("sort_order"));

    private final JdbcTemplate jdbc;

    public JdbcCategoryDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Category> findAll() {
        return jdbc.query(FIND_ALL, CATEGORY_ROW_MAPPER);
    }

    @Override
    public Optional<Category> findById(long id) {
        return jdbc.query(FIND_BY_ID, CATEGORY_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Category> findBySlug(String slug) {
        return jdbc.query(FIND_BY_SLUG, CATEGORY_ROW_MAPPER, slug).stream().findFirst();
    }

    @Override
    public Map<Long, Integer> countActiveItems() {
        Map<Long, Integer> counts = new HashMap<>();
        jdbc.query(COUNT_ACTIVE_ITEMS, rs -> {
            counts.put(rs.getLong("category_id"), rs.getInt("item_count"));
        });
        return counts;
    }
}
