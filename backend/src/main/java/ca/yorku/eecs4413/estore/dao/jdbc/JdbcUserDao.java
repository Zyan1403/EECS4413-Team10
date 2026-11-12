package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.User;

/** {@link UserDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcUserDao implements UserDao {

    private static final String SELECT_USER = """
            SELECT id, email, password_hash, first_name, last_name, phone, role, created_at, updated_at
            FROM users
            """;

    private static final String INSERT = """
            INSERT INTO users (email, password_hash, first_name, last_name, phone, role)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String FIND_BY_ID = SELECT_USER + "WHERE id = ?";

    private static final String FIND_BY_EMAIL = SELECT_USER + "WHERE lower(email) = lower(?)";

    private static final String SEARCH = SELECT_USER
            + "WHERE (first_name || ' ' || last_name || ' ' || email) ILIKE ? ORDER BY id LIMIT ? OFFSET ?";

    private static final String COUNT = """
            SELECT COUNT(*) FROM users
            WHERE (first_name || ' ' || last_name || ' ' || email) ILIKE ?
            """;

    private static final String UPDATE_PROFILE = """
            UPDATE users SET first_name = ?, last_name = ?, phone = ?, updated_at = now()
            WHERE id = ?
            """;

    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> new User(
            rs.getLong("id"),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("phone"),
            rs.getString("role"),
            Rows.instant(rs, "created_at"),
            Rows.instant(rs, "updated_at"));

    private final JdbcTemplate jdbc;

    public JdbcUserDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(User user) {
        Long id = jdbc.queryForObject(INSERT, Long.class,
                user.email(), user.passwordHash(), user.firstName(), user.lastName(), user.phone(), user.role());
        return id;
    }

    @Override
    public Optional<User> findById(long id) {
        return jdbc.query(FIND_BY_ID, USER_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jdbc.query(FIND_BY_EMAIL, USER_ROW_MAPPER, email).stream().findFirst();
    }

    @Override
    public List<User> search(String query, int limit, int offset) {
        return jdbc.query(SEARCH, USER_ROW_MAPPER, Rows.containsPattern(query), limit, offset);
    }

    @Override
    public long count(String query) {
        Long total = jdbc.queryForObject(COUNT, Long.class, Rows.containsPattern(query));
        return total;
    }

    @Override
    public boolean updateProfile(long id, String firstName, String lastName, String phone) {
        return jdbc.update(UPDATE_PROFILE, firstName, lastName, phone, id) > 0;
    }
}
