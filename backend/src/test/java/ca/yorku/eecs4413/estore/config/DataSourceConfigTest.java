package ca.yorku.eecs4413.estore.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Checks the connection pool is built from the settings. The pool opens connections only
 * when first used, so these tests run without a database.
 */
class DataSourceConfigTest {

    /** Test values only. RequiredSettings needs all of them before the pool is created. */
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(RequiredSettings.class, DataSourceConfig.class)
            .withPropertyValues(
                    "spring.datasource.url=jdbc:postgresql://localhost:5433/estore?sslmode=disable",
                    "spring.datasource.username=estore",
                    "spring.datasource.password=test-password",
                    "app.jwt.secret=test-secret",
                    "app.cors.allowed-origins=http://localhost:5173",
                    "app.db.pool.max-size=10",
                    "app.db.pool.connection-timeout=30s",
                    "app.db.pool.fail-fast=true");

    @Test
    void buildsOnePoolFromTheSettings() {
        context.withPropertyValues("app.db.pool.max-size=7", "app.db.pool.connection-timeout=5s").run(ctx -> {
            assertThat(ctx).hasSingleBean(HikariDataSource.class);
            HikariDataSource pool = ctx.getBean(HikariDataSource.class);
            assertThat(pool.getPoolName()).isEqualTo(DataSourceConfig.POOL_NAME);
            assertThat(pool.getJdbcUrl()).isEqualTo("jdbc:postgresql://localhost:5433/estore?sslmode=disable");
            assertThat(pool.getUsername()).isEqualTo("estore");
            assertThat(pool.getMaximumPoolSize()).isEqualTo(7);
            assertThat(pool.getConnectionTimeout()).isEqualTo(5_000);
            assertThat(pool.getInitializationFailTimeout()).isEqualTo(1);
        });
    }

    @Test
    void failFastFalseLetsTheAppStartBeforeTheDatabase() {
        context.withPropertyValues("app.db.pool.fail-fast=false").run(ctx ->
                assertThat(ctx.getBean(HikariDataSource.class).getInitializationFailTimeout()).isEqualTo(-1));
    }

    @Test
    void missingPasswordGivesTheRequiredSettingsMessage() {
        new ApplicationContextRunner()
                .withUserConfiguration(RequiredSettings.class, DataSourceConfig.class)
                .withPropertyValues(
                        "spring.datasource.url=jdbc:postgresql://localhost:5433/estore",
                        "spring.datasource.username=estore",
                        "app.jwt.secret=test-secret",
                        "app.cors.allowed-origins=http://localhost:5173",
                        "app.db.pool.max-size=10",
                        "app.db.pool.connection-timeout=30s")
                .run(ctx -> assertThat(ctx.getStartupFailure())
                        .rootCause()
                        .hasMessageContaining("Missing required setting(s): DB_PASSWORD"));
    }

    @Test
    void zeroPoolSizeStopsStartup() {
        context.withPropertyValues("app.db.pool.max-size=0").run(ctx -> assertThat(ctx.getStartupFailure())
                .rootCause()
                .hasMessageContaining("app.db.pool.max-size (DB_POOL_SIZE) must be at least 1"));
    }

    @Test
    void settingsRejectBadValues() {
        assertThatThrownBy(() -> new DatabasePoolSettings(0, Duration.ofSeconds(30), true))
                .hasMessageContaining("DB_POOL_SIZE");
        assertThatThrownBy(() -> new DatabasePoolSettings(5, Duration.ofMillis(100), true))
                .hasMessageContaining("DB_CONNECTION_TIMEOUT");
        assertThatThrownBy(() -> new DatabasePoolSettings(5, null, true))
                .hasMessageContaining("DB_CONNECTION_TIMEOUT");
    }

    @Test
    void logsTheUrlWithoutItsOptions() {
        assertThat(DataSourceConfig.withoutQuery("jdbc:postgresql://h/db?user=a&password=secret"))
                .isEqualTo("jdbc:postgresql://h/db");
        assertThat(DataSourceConfig.withoutQuery("jdbc:postgresql://h/db")).isEqualTo("jdbc:postgresql://h/db");
    }
}
