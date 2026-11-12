package ca.yorku.eecs4413.estore.dao.jdbc;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.InventoryLogDao;
import ca.yorku.eecs4413.estore.model.InventoryLogEntry;

/** {@link InventoryLogDao} implemented with {@link JdbcTemplate} and parameterized SQL. */
@Repository
public class JdbcInventoryLogDao implements InventoryLogDao {

    private static final String INSERT = """
            INSERT INTO inventory_log (item_id, change, quantity_after, reason, order_id, changed_by, note)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String FIND_BY_ITEM = """
            SELECT id, item_id, change, quantity_after, reason, order_id, changed_by, note, created_at
            FROM inventory_log
            WHERE item_id = ?
            ORDER BY created_at DESC, id DESC
            LIMIT ? OFFSET ?
            """;

    private static final String COUNT_BY_ITEM = "SELECT COUNT(*) FROM inventory_log WHERE item_id = ?";

    private static final RowMapper<InventoryLogEntry> LOG_ROW_MAPPER = (rs, rowNum) -> new InventoryLogEntry(
            rs.getLong("id"),
            rs.getLong("item_id"),
            rs.getInt("change"),
            rs.getInt("quantity_after"),
            rs.getString("reason"),
            Rows.longOrNull(rs, "order_id"),
            Rows.longOrNull(rs, "changed_by"),
            rs.getString("note"),
            Rows.instant(rs, "created_at"));

    private final JdbcTemplate jdbc;

    public JdbcInventoryLogDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insert(InventoryLogEntry e) {
        Long id = jdbc.queryForObject(INSERT, Long.class,
                e.itemId(), e.change(), e.quantityAfter(), e.reason(), e.orderId(), e.changedBy(), e.note());
        return id;
    }

    @Override
    public List<InventoryLogEntry> findByItemId(long itemId, int limit, int offset) {
        return jdbc.query(FIND_BY_ITEM, LOG_ROW_MAPPER, itemId, limit, offset);
    }

    @Override
    public long countByItemId(long itemId) {
        Long total = jdbc.queryForObject(COUNT_BY_ITEM, Long.class, itemId);
        return total;
    }
}
