package com.sladamos.trips.infrastructure.migration;

import java.util.Set;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.sql.init.dependency.DatabaseInitializerDetector;

public class TripsMigrationsDetector implements DatabaseInitializerDetector {

    private static final int AFTER_OTHER_MODULES = 130;

    @Override
    public Set<String> detect(ConfigurableListableBeanFactory beanFactory) {
        String[] names = beanFactory.getBeanNamesForType(TripsMigrations.class, true, false);
        return Set.of(names);
    }

    @Override
    public int getOrder() {
        return AFTER_OTHER_MODULES;
    }
}
