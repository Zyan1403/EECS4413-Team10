package ca.yorku.eecs4413.estore.service;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.HealthDao;

/** Reports whether the backend can reach its database. */
@Service
public class HealthService {

    private final HealthDao healthDao;

    public HealthService(HealthDao healthDao) {
        this.healthDao = healthDao;
    }

    public boolean isHealthy() {
        return healthDao.isDatabaseReachable();
    }
}
