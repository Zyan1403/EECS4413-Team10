package ca.yorku.eecs4413.estore.dao;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import ca.yorku.eecs4413.estore.dao.jdbc.JdbcDaoFactory;

/**
 * Picks the {@link DaoFactory} and registers each DAO it makes as a Spring bean, so
 * services keep asking for the one DAO they need (e.g. {@code ItemDao}) and never see the
 * factory or the storage behind it.
 *
 * <p>This class is in the DAO layer, not {@code config}, because only the DAO layer may
 * refer to DAO classes ({@code LayeredArchitectureTest} enforces that).
 */
@Configuration
public class DaoConfig {

    /**
     * The factory named by {@code app.dao.implementation}. Stops startup with a clear
     * message if the name is unknown.
     */
    @Bean
    public DaoFactory daoFactory(@Value("${app.dao.implementation}") String implementation, JdbcTemplate jdbc) {
        return switch (implementation.trim().toLowerCase(Locale.ROOT)) {
            case "jdbc" -> new JdbcDaoFactory(jdbc);
            default -> throw new IllegalStateException(
                    "Unknown app.dao.implementation '" + implementation + "'. Supported values: jdbc");
        };
    }

    // One bean per DAO, each taken from the factory.

    @Bean
    public UserDao userDao(DaoFactory factory) {
        return factory.userDao();
    }

    @Bean
    public AddressDao addressDao(DaoFactory factory) {
        return factory.addressDao();
    }

    @Bean
    public PaymentMethodDao paymentMethodDao(DaoFactory factory) {
        return factory.paymentMethodDao();
    }

    @Bean
    public CategoryDao categoryDao(DaoFactory factory) {
        return factory.categoryDao();
    }

    @Bean
    public ItemDao itemDao(DaoFactory factory) {
        return factory.itemDao();
    }

    @Bean
    public CartDao cartDao(DaoFactory factory) {
        return factory.cartDao();
    }

    @Bean
    public WishlistDao wishlistDao(DaoFactory factory) {
        return factory.wishlistDao();
    }

    @Bean
    public OrderDao orderDao(DaoFactory factory) {
        return factory.orderDao();
    }

    @Bean
    public InventoryLogDao inventoryLogDao(DaoFactory factory) {
        return factory.inventoryLogDao();
    }

    @Bean
    public ReviewDao reviewDao(DaoFactory factory) {
        return factory.reviewDao();
    }

    @Bean
    public HealthDao healthDao(DaoFactory factory) {
        return factory.healthDao();
    }
}
