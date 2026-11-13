package ca.yorku.eecs4413.estore.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;

import com.zaxxer.hikari.HikariDataSource;

/**
 * Creates the one database connection pool that the whole backend shares.
 *
 * <p><b>Singleton:</b> Spring creates this bean once and gives the same instance to every
 * user (the {@code JdbcTemplate}, Flyway, and through them every DAO). Opening a database
 * connection is slow, so all requests borrow connections from this pool and return them.
 * We let Spring manage the single instance rather than writing a static
 * {@code getInstance()}, so the pool can still be configured per profile and replaced in tests.
 *
 * <p><b>Configurable:</b> where the database is comes from {@code spring.datasource.*}
 * (DATABASE_URL, DB_USER, DB_PASSWORD) and how big the pool is comes from
 * {@link DatabasePoolSettings}. Nothing about the database is hard-coded.
 */
@Configuration
@EnableConfigurationProperties(DatabasePoolSettings.class)
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    /** Name shown in logs and in connection errors. */
    static final String POOL_NAME = "estore-db";

    /**
     * The shared connection pool. Connections are opened when they are first needed, not
     * here. {@code @DependsOn} makes {@link RequiredSettings} run first, so a missing
     * password gives its clear message instead of a placeholder error from this method.
     */
    @Bean(destroyMethod = "close")
    @DependsOn("requiredSettings")
    public HikariDataSource dataSource(
            @Value("${spring.datasource.url}") String url,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password}") String password,
            DatabasePoolSettings pool) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setPoolName(POOL_NAME);
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setMaximumPoolSize(pool.maxSize());
        dataSource.setConnectionTimeout(pool.connectionTimeout().toMillis());
        // Hikari: 1 = try one connection at startup and fail if it doesn't work; -1 = don't try.
        dataSource.setInitializationFailTimeout(pool.failFast() ? 1 : -1);

        log.info("Database pool '{}' -> {} (max {} connections, fail fast: {})",
                POOL_NAME, withoutQuery(url), pool.maxSize(), pool.failFast());
        return dataSource;
    }

    /** The URL without its {@code ?...} part, so options such as a password never reach the logs. */
    static String withoutQuery(String url) {
        int query = url.indexOf('?');
        return query < 0 ? url : url.substring(0, query);
    }
}
