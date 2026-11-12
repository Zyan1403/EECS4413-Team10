package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.model.PaymentMethod;

/** {@link PaymentMethodDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcPaymentMethodDao implements PaymentMethodDao {

    private static final String SELECT_CARD = """
            SELECT id, user_id, card_holder, card_brand, card_last4, exp_month, exp_year, token,
                   billing_address_id, is_default, created_at
            FROM payment_methods
            """;

    private static final String INSERT = """
            INSERT INTO payment_methods (user_id, card_holder, card_brand, card_last4, exp_month,
                                         exp_year, token, billing_address_id, is_default)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String FIND_BY_USER = SELECT_CARD + "WHERE user_id = ? ORDER BY id";

    private static final String FIND_DEFAULT = SELECT_CARD + "WHERE user_id = ? AND is_default";

    private static final String UNSET_DEFAULT = """
            UPDATE payment_methods SET is_default = false
            WHERE user_id = ? AND is_default
            """;

    private static final String DELETE = "DELETE FROM payment_methods WHERE id = ? AND user_id = ?";

    private static final RowMapper<PaymentMethod> CARD_ROW_MAPPER = (rs, rowNum) -> new PaymentMethod(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getString("card_holder"),
            rs.getString("card_brand"),
            rs.getString("card_last4"),
            rs.getInt("exp_month"),
            rs.getInt("exp_year"),
            rs.getString("token"),
            Rows.longOrNull(rs, "billing_address_id"),
            rs.getBoolean("is_default"),
            Rows.instant(rs, "created_at"));

    private final JdbcTemplate jdbc;

    public JdbcPaymentMethodDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(PaymentMethod c) {
        Long id = jdbc.queryForObject(INSERT, Long.class,
                c.userId(), c.cardHolder(), c.cardBrand(), c.cardLast4(), c.expMonth(), c.expYear(),
                c.token(), c.billingAddressId(), c.isDefault());
        return id;
    }

    @Override
    public List<PaymentMethod> findByUserId(long userId) {
        return jdbc.query(FIND_BY_USER, CARD_ROW_MAPPER, userId);
    }

    @Override
    public Optional<PaymentMethod> findDefault(long userId) {
        return jdbc.query(FIND_DEFAULT, CARD_ROW_MAPPER, userId).stream().findFirst();
    }

    @Override
    public void unsetDefault(long userId) {
        jdbc.update(UNSET_DEFAULT, userId);
    }

    @Override
    public boolean delete(long id, long userId) {
        return jdbc.update(DELETE, id, userId) > 0;
    }
}
