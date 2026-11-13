/**
 * DAO layer (Data Access Object pattern): the only place SQL lives.
 *
 * <p>Each table gets an interface here (e.g. {@code ItemDao}) and a JDBC implementation in
 * {@code dao.jdbc} (e.g. {@code JdbcItemDao}). Services depend on the interface only, so the
 * storage can change without touching business logic.
 *
 * <p>DAOs are not created by component scanning. {@link ca.yorku.eecs4413.estore.dao.DaoFactory}
 * (Abstract Factory) creates them all, and {@link ca.yorku.eecs4413.estore.dao.DaoConfig}
 * registers each one as a bean. A new DAO needs a method on the factory interface, a line
 * in {@code JdbcDaoFactory} and a bean method in {@code DaoConfig}.
 *
 * <p>Rules: SQL and row mapping only, never business rules. Always use parameterized
 * queries ({@code ?} placeholders), never SQL built from user input. May use {@code model};
 * must not use {@code service} or {@code controller}.
 */
package ca.yorku.eecs4413.estore.dao;
