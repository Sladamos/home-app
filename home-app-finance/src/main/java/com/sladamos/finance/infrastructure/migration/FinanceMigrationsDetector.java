package com.sladamos.finance.infrastructure.migration;

import java.util.Set;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.sql.init.dependency.DatabaseInitializerDetector;

public class FinanceMigrationsDetector implements DatabaseInitializerDetector {

    private static final int AFTER_OTHER_MODULES = 100;

    @Override
    public Set<String> detect(ConfigurableListableBeanFactory beanFactory) {
        String[] names = beanFactory.getBeanNamesForType(FinanceMigrations.class, true, false);
        return Set.of(names);
    }

    @Override
    public int getOrder() {
        return AFTER_OTHER_MODULES;
    }
}
