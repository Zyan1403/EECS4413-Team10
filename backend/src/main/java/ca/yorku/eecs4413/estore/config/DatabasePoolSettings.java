package ca.yorku.eecs4413.estore.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tuning for the database connection pool, read from {@code app.db.pool.*}.
 * Defaults are in {@code application.properties}; each one can be overridden by an
 * environment variable (see the README) without changing any code.
 *
 * @param maxSize           most connections open at once ({@code DB_POOL_SIZE})
 * @param connectionTimeout how long a request waits for a free connection before failing
 *                          ({@code DB_CONNECTION_TIMEOUT}, e.g. {@code 30s})
 * @param failFast          true: stop startup if the database can't be reached.
 *                          false: start anyway and connect when the database is ready
 *                          (used by Docker, where the database container may start later)
 */
@ConfigurationProperties("app.db.pool")
public record DatabasePoolSettings(int maxSize, Duration connectionTimeout, boolean failFast) {

    /** HikariCP rejects connection timeouts shorter than this. */
    static final Duration MIN_CONNECTION_TIMEOUT = Duration.ofMillis(250);

    /** Rejects bad values at startup with a message that names the setting. */
    public DatabasePoolSettings {
        if (maxSize < 1) {
            throw new IllegalArgumentException("app.db.pool.max-size (DB_POOL_SIZE) must be at least 1, got " + maxSize);
        }
        if (connectionTimeout == null || connectionTimeout.compareTo(MIN_CONNECTION_TIMEOUT) < 0) {
            throw new IllegalArgumentException("app.db.pool.connection-timeout (DB_CONNECTION_TIMEOUT) must be at least "
                    + MIN_CONNECTION_TIMEOUT.toMillis() + "ms, got " + connectionTimeout);
        }
    }
}
