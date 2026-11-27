package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.HealthDao;

/** The health check reports exactly what the database check says. */
class HealthServiceTest {

    private final HealthDao healthDao = mock(HealthDao.class);
    private final HealthService service = new HealthService(healthDao);

    @Test
    void healthyWhenTheDatabaseIsReachable() {
        when(healthDao.isDatabaseReachable()).thenReturn(true);

        assertThat(service.isHealthy()).isTrue();
    }

    @Test
    void unhealthyWhenTheDatabaseIsNotReachable() {
        when(healthDao.isDatabaseReachable()).thenReturn(false);

        assertThat(service.isHealthy()).isFalse();
    }
}
