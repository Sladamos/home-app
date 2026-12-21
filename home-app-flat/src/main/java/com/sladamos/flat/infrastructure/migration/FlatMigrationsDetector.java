package com.sladamos.flat.infrastructure.migration;

import java.util.Set;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.sql.init.dependency.DatabaseInitializerDetector;

public class FlatMigrationsDetector implements DatabaseInitializerDetector {

    private static final int AFTER_OTHER_MODULES = 120;

    @Override
    public Set<String> detect(ConfigurableListableBeanFactory beanFactory) {
        String[] names = beanFactory.getBeanNamesForType(FlatMigrations.class, true, false);
        return Set.of(names);
    }

    @Override
    public int getOrder() {
        return AFTER_OTHER_MODULES;
    }
}
