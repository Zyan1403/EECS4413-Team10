package ca.yorku.eecs4413.estore.dao.jdbc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;

/** {@link OrderDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcOrderDao implements OrderDao {

    private static final String SELECT_ORDER = """
            SELECT o.id, o.user_id, o.status, o.subtotal, o.tax, o.shipping_cost, o.total,
                   o.ship_full_name, o.ship_street, o.ship_city, o.ship_province, o.ship_country,
                   o.ship_postal_code, o.ship_phone, o.card_brand, o.card_last4,
                   o.payment_reference, o.created_at
            FROM orders o
            """;

    private static final String INSERT = """
            INSERT INTO orders (user_id, status, subtotal, tax, shipping_cost, total,
                                ship_full_name, ship_street, ship_city, ship_province, ship_country,
                                ship_postal_code, ship_phone, card_brand, card_last4, payment_reference)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String INSERT_LINE = """
            INSERT INTO order_items (order_id, item_id, item_name, unit_price, quantity)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_ID = SELECT_ORDER + "WHERE o.id = ?";

    private static final String FIND_LINES = """
            SELECT id, order_id, item_id, item_name, unit_price, quantity
            FROM order_items
            WHERE order_id = ?
            ORDER BY id
            """;

    /** A customer's own history leaves out denied attempts (only kept for the bonus feature). */
    private static final String FIND_BY_USER = SELECT_ORDER
            + "WHERE o.user_id = ? AND o.status <> 'PAYMENT_DENIED' ORDER BY o.created_at DESC, o.id DESC LIMIT ? OFFSET ?";

    private static final String COUNT_BY_USER = """
            SELECT COUNT(*) FROM orders
            WHERE user_id = ? AND status <> 'PAYMENT_DENIED'
            """;

    /**
     * The admin's filters. Each one is skipped when its value is NULL. Every placeholder is
     * cast so Postgres knows its type even when the value is NULL, and each filter's value is
     * passed twice (once for the NULL test, once for the comparison). Dates are inclusive and
     * read as UTC days.
     */
    private static final String FILTERS = """
            WHERE (CAST(? AS BIGINT) IS NULL OR o.user_id = CAST(? AS BIGINT))
              AND (CAST(? AS BIGINT) IS NULL OR EXISTS (
                    SELECT 1 FROM order_items oi
                    WHERE oi.order_id = o.id AND oi.item_id = CAST(? AS BIGINT)))
              AND (CAST(? AS DATE) IS NULL
                    OR o.created_at >= CAST(CAST(? AS DATE) AS TIMESTAMP) AT TIME ZONE 'UTC')
              AND (CAST(? AS DATE) IS NULL
                    OR o.created_at < (CAST(CAST(? AS DATE) AS TIMESTAMP) + INTERVAL '1 day') AT TIME ZONE 'UTC')
            """;

    private static final String SEARCH = SELECT_ORDER + FILTERS + "ORDER BY o.created_at DESC, o.id DESC LIMIT ? OFFSET ?";

    private static final String COUNT = "SELECT COUNT(*) FROM orders o " + FILTERS;

    private static final RowMapper<Order> ORDER_ROW_MAPPER = (rs, rowNum) -> new Order(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getString("status"),
            rs.getBigDecimal("subtotal"),
            rs.getBigDecimal("tax"),
            rs.getBigDecimal("shipping_cost"),
            rs.getBigDecimal("total"),
            rs.getString("ship_full_name"),
            rs.getString("ship_street"),
            rs.getString("ship_city"),
            rs.getString("ship_province"),
            rs.getString("ship_country"),
            rs.getString("ship_postal_code"),
            rs.getString("ship_phone"),
            rs.getString("card_brand"),
            rs.getString("card_last4"),
            rs.getString("payment_reference"),
            Rows.instant(rs, "created_at"));

    private static final RowMapper<OrderItem> LINE_ROW_MAPPER = (rs, rowNum) -> new OrderItem(
            rs.getLong("id"),
            rs.getLong("order_id"),
            rs.getLong("item_id"),
            rs.getString("item_name"),
            rs.getBigDecimal("unit_price"),
            rs.getInt("quantity"));

    private final JdbcTemplate jdbc;

    public JdbcOrderDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(Order o) {
        Long id = jdbc.queryForObject(INSERT, Long.class,
                o.userId(), o.status(), o.subtotal(), o.tax(), o.shippingCost(), o.total(),
                o.shipFullName(), o.shipStreet(), o.shipCity(), o.shipProvince(), o.shipCountry(),
                o.shipPostalCode(), o.shipPhone(), o.cardBrand(), o.cardLast4(), o.paymentReference());
        return id;
    }

    @Override
    public void insertLine(OrderItem line) {
        jdbc.update(INSERT_LINE, line.orderId(), line.itemId(), line.itemName(), line.unitPrice(), line.quantity());
    }

    @Override
    public Optional<Order> findById(long id) {
        return jdbc.query(FIND_BY_ID, ORDER_ROW_MAPPER, id).stream().findFirst();
    }

    @Override
    public List<OrderItem> findLines(long orderId) {
        return jdbc.query(FIND_LINES, LINE_ROW_MAPPER, orderId);
    }

    @Override
    public List<Order> findByUserId(long userId, int limit, int offset) {
        return jdbc.query(FIND_BY_USER, ORDER_ROW_MAPPER, userId, limit, offset);
    }

    @Override
    public long countByUserId(long userId) {
        Long total = jdbc.queryForObject(COUNT_BY_USER, Long.class, userId);
        return total;
    }

    @Override
    public List<Order> search(Long customerId, Long itemId, LocalDate from, LocalDate to, int limit, int offset) {
        return jdbc.query(SEARCH, ORDER_ROW_MAPPER,
                customerId, customerId, itemId, itemId, from, from, to, to, limit, offset);
    }

    @Override
    public long count(Long customerId, Long itemId, LocalDate from, LocalDate to) {
        Long total = jdbc.queryForObject(COUNT, Long.class,
                customerId, customerId, itemId, itemId, from, from, to, to);
        return total;
    }
}
