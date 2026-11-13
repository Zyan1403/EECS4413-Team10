package ca.yorku.eecs4413.estore.dao.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import ca.yorku.eecs4413.estore.dao.DaoFactory;

/** Checks the JDBC factory builds every DAO once. No database is needed to create them. */
class JdbcDaoFactoryTest {

    private final DaoFactory factory = new JdbcDaoFactory(new JdbcTemplate());

    @Test
    void createsTheJdbcVersionOfEveryDao() {
        assertThat(factory.userDao()).isInstanceOf(JdbcUserDao.class);
        assertThat(factory.addressDao()).isInstanceOf(JdbcAddressDao.class);
        assertThat(factory.paymentMethodDao()).isInstanceOf(JdbcPaymentMethodDao.class);
        assertThat(factory.categoryDao()).isInstanceOf(JdbcCategoryDao.class);
        assertThat(factory.itemDao()).isInstanceOf(JdbcItemDao.class);
        assertThat(factory.cartDao()).isInstanceOf(JdbcCartDao.class);
        assertThat(factory.wishlistDao()).isInstanceOf(JdbcWishlistDao.class);
        assertThat(factory.orderDao()).isInstanceOf(JdbcOrderDao.class);
        assertThat(factory.inventoryLogDao()).isInstanceOf(JdbcInventoryLogDao.class);
        assertThat(factory.reviewDao()).isInstanceOf(JdbcReviewDao.class);
        assertThat(factory.healthDao()).isInstanceOf(JdbcHealthDao.class);
    }

    @Test
    void returnsTheSameInstanceEveryTime() {
        assertThat(factory.itemDao()).isSameAs(factory.itemDao());
        assertThat(factory.userDao()).isSameAs(factory.userDao());
        assertThat(factory.orderDao()).isSameAs(factory.orderDao());
    }
}
