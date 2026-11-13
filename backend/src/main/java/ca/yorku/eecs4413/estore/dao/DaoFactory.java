package ca.yorku.eecs4413.estore.dao;

/**
 * <b>Abstract Factory</b> for the DAO layer: one object that creates the whole family of
 * DAOs for one kind of storage.
 *
 * <p>{@code dao.jdbc.JdbcDaoFactory} makes the PostgreSQL ({@code JdbcTemplate}) versions.
 * Another storage, e.g. an in-memory version for tests, would be a second factory class.
 * {@link DaoConfig} picks the factory from the {@code app.dao.implementation} setting, so
 * switching storage changes one setting and no service code.
 *
 * <p>Each method returns the same DAO instance every time it is called.
 */
public interface DaoFactory {

    UserDao userDao();

    AddressDao addressDao();

    PaymentMethodDao paymentMethodDao();

    CategoryDao categoryDao();

    ItemDao itemDao();

    CartDao cartDao();

    WishlistDao wishlistDao();

    OrderDao orderDao();

    InventoryLogDao inventoryLogDao();

    ReviewDao reviewDao();

    HealthDao healthDao();
}
