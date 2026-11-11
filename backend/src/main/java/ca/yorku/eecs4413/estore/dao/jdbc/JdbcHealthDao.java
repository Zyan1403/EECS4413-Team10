package ca.yorku.eecs4413.estore.dao.jdbc;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import ca.yorku.eecs4413.estore.dao.HealthDao;

/** {@link HealthDao} that runs {@code SELECT 1} against the connection pool. */
@Repository
public class JdbcHealthDao implements HealthDao {

    private final JdbcTemplate jdbc;

    public JdbcHealthDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean isDatabaseReachable() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return true;
        } catch (DataAccessException e) {
            return false;
        }
    }
}
