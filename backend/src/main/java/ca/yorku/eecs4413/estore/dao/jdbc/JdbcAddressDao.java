package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.model.Address;

/** {@link AddressDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcAddressDao implements AddressDao {

    private static final String SELECT_ADDRESS = """
            SELECT id, user_id, kind, full_name, street, city, province, country, postal_code,
                   phone, is_default, created_at
            FROM addresses
            """;

    private static final String INSERT = """
            INSERT INTO addresses (user_id, kind, full_name, street, city, province, country,
                                   postal_code, phone, is_default)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String FIND_BY_ID = SELECT_ADDRESS + "WHERE id = ?";

    private static final String FIND_BY_USER = SELECT_ADDRESS + "WHERE user_id = ? ORDER BY id";

    private static final String FIND_DEFAULT = SELECT_ADDRESS + "WHERE user_id = ? AND kind = ? AND is_default";

    private static final String UPDATE = """
            UPDATE addresses
            SET kind = ?, full_name = ?, street = ?, city = ?, province = ?, country = ?,
                postal_code = ?, phone = ?, is_default = ?
            WHERE id = ? AND user_id = ?
            """;

    private static final String UNSET_DEFAULT = """
            UPDATE addresses SET is_default = false
            WHERE user_id = ? AND kind = ? AND is_default
            """;

    private static final String DELETE = "DELETE FROM addresses WHERE id = ? AND user_id = ?";

    private static final RowMapper<Address> ADDRESS_ROW_MAPPER = (rs, rowNum) -> new Address(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getString("kind"),
            rs.getString("full_name"),
            rs.getString("street"),
            rs.getString("city"),
            rs.getString("province"),
            rs.getString("country"),
            rs.getString("postal_code"),
            rs.getString("phone"),
            rs.getBoolean("is_default"),
            Rows.instant(rs, "created_at"));

    private final JdbcTemplate jdbc;

    public JdbcAddressDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(Address a) {
        Long id = jdbc.queryForObject(INSERT, Long.class,
                a.userId(), a.kind(), a.fullName(), a.street(), a.city(), a.province(), a.country(),
                a.postalCode(), a.phone(), a.isDefault());
        return id;
    }

    @Override
    public Optional<Address> findById(long id) {
        return jdbc.query(FIND_BY_ID, ADDRESS_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public List<Address> findByUserId(long userId) {
        return jdbc.query(FIND_BY_USER, ADDRESS_ROW_MAPPER, userId);
    }

    @Override
    public Optional<Address> findDefault(long userId, String kind) {
        return jdbc.query(FIND_DEFAULT, ADDRESS_ROW_MAPPER, userId, kind).stream().findFirst();
    }

    @Override
    public boolean update(Address a) {
        return jdbc.update(UPDATE,
                a.kind(), a.fullName(), a.street(), a.city(), a.province(), a.country(),
                a.postalCode(), a.phone(), a.isDefault(), a.id(), a.userId()) > 0;
    }

    @Override
    public void unsetDefault(long userId, String kind) {
        jdbc.update(UNSET_DEFAULT, userId, kind);
    }

    @Override
    public boolean delete(long id, long userId) {
        return jdbc.update(DELETE, id, userId) > 0;
    }
}
