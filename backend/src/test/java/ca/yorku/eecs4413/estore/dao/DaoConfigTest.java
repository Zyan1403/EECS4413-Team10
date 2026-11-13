package ca.yorku.eecs4413.estore.dao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;

import ca.yorku.eecs4413.estore.dao.jdbc.JdbcDaoFactory;
import ca.yorku.eecs4413.estore.dao.jdbc.JdbcItemDao;

/**
 * Starts a small Spring context with only {@link DaoConfig} to check that the setting picks
 * the factory and that each DAO bean comes from it. No database is needed.
 */
class DaoConfigTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(DaoConfig.class)
            .withBean(JdbcTemplate.class, () -> new JdbcTemplate(mock(DataSource.class)));

    @Test
    void jdbcSettingRegistersTheJdbcDaos() {
        context.withPropertyValues("app.dao.implementation=jdbc").run(ctx -> {
            assertThat(ctx).hasNotFailed();
            DaoFactory factory = ctx.getBean(DaoFactory.class);
            assertThat(factory).isInstanceOf(JdbcDaoFactory.class);
            // Exactly one bean per DAO interface, and it's the factory's instance.
            assertThat(ctx).hasSingleBean(ItemDao.class);
            assertThat(ctx.getBean(ItemDao.class)).isInstanceOf(JdbcItemDao.class).isSameAs(factory.itemDao());
            assertThat(ctx.getBean(UserDao.class)).isSameAs(factory.userDao());
            assertThat(ctx.getBean(HealthDao.class)).isSameAs(factory.healthDao());
        });
    }

    @Test
    void settingIgnoresCaseAndSpaces() {
        context.withPropertyValues("app.dao.implementation= JDBC ").run(ctx ->
                assertThat(ctx.getBean(DaoFactory.class)).isInstanceOf(JdbcDaoFactory.class));
    }

    @Test
    void unknownSettingStopsStartupWithAClearMessage() {
        context.withPropertyValues("app.dao.implementation=mongo").run(ctx -> {
            assertThat(ctx).hasFailed();
            assertThat(ctx.getStartupFailure())
                    .rootCause()
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Unknown app.dao.implementation 'mongo'");
        });
    }
}
