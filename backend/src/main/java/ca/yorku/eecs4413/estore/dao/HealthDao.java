package ca.yorku.eecs4413.estore.dao;

/** Checks the database connection, so the health check never touches JDBC directly. */
public interface HealthDao {

    boolean isDatabaseReachable();
}
