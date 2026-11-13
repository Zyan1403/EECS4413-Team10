package ca.yorku.eecs4413.estore.dao.jdbc;

import org.springframework.jdbc.core.JdbcTemplate;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.CartDao;
import ca.yorku.eecs4413.estore.dao.CategoryDao;
import ca.yorku.eecs4413.estore.dao.DaoFactory;
import ca.yorku.eecs4413.estore.dao.HealthDao;
import ca.yorku.eecs4413.estore.dao.InventoryLogDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.ReviewDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.dao.WishlistDao;

/**
 * {@link DaoFactory} that makes the PostgreSQL DAOs. Every DAO is created once, here, and
 * shares the one {@link JdbcTemplate} (and so the one connection pool).
 */
public class JdbcDaoFactory implements DaoFactory {

    private final UserDao userDao;
    private final AddressDao addressDao;
    private final PaymentMethodDao paymentMethodDao;
    private final CategoryDao categoryDao;
    private final ItemDao itemDao;
    private final CartDao cartDao;
    private final WishlistDao wishlistDao;
    private final OrderDao orderDao;
    private final InventoryLogDao inventoryLogDao;
    private final ReviewDao reviewDao;
    private final HealthDao healthDao;

    public JdbcDaoFactory(JdbcTemplate jdbc) {
        this.userDao = new JdbcUserDao(jdbc);
        this.addressDao = new JdbcAddressDao(jdbc);
        this.paymentMethodDao = new JdbcPaymentMethodDao(jdbc);
        this.categoryDao = new JdbcCategoryDao(jdbc);
        this.itemDao = new JdbcItemDao(jdbc);
        this.cartDao = new JdbcCartDao(jdbc);
        this.wishlistDao = new JdbcWishlistDao(jdbc);
        this.orderDao = new JdbcOrderDao(jdbc);
        this.inventoryLogDao = new JdbcInventoryLogDao(jdbc);
        this.reviewDao = new JdbcReviewDao(jdbc);
        this.healthDao = new JdbcHealthDao(jdbc);
    }

    @Override
    public UserDao userDao() {
        return userDao;
    }

    @Override
    public AddressDao addressDao() {
        return addressDao;
    }

    @Override
    public PaymentMethodDao paymentMethodDao() {
        return paymentMethodDao;
    }

    @Override
    public CategoryDao categoryDao() {
        return categoryDao;
    }

    @Override
    public ItemDao itemDao() {
        return itemDao;
    }

    @Override
    public CartDao cartDao() {
        return cartDao;
    }

    @Override
    public WishlistDao wishlistDao() {
        return wishlistDao;
    }

    @Override
    public OrderDao orderDao() {
        return orderDao;
    }

    @Override
    public InventoryLogDao inventoryLogDao() {
        return inventoryLogDao;
    }

    @Override
    public ReviewDao reviewDao() {
        return reviewDao;
    }

    @Override
    public HealthDao healthDao() {
        return healthDao;
    }
}
