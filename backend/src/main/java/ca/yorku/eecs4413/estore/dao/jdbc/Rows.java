package ca.yorku.eecs4413.estore.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;

/** Small helpers shared by the row mappers in this package. */
final class Rows {

    private Rows() {
    }

    /** A {@code TIMESTAMPTZ} column as an {@link Instant}, or null if the column is NULL. */
    static Instant instant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    /** A {@code BIGINT} column that may be NULL. */
    static Long longOrNull(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    /**
     * Turns a search term into a {@code LIKE} pattern that matches it anywhere. {@code %},
     * {@code _} and {@code \} typed by the user are escaped so they match themselves. A null
     * or blank term gives {@code %}, which matches everything.
     */
    static String containsPattern(String term) {
        if (term == null || term.isBlank()) {
            return "%";
        }
        String escaped = term.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
