package com.sladamos.launcher;

import java.util.Arrays;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

public class PersistentDatabaseCheck implements ApplicationListener<ApplicationEnvironmentPreparedEvent> {

    private static final String DATABASE_URL = "spring.datasource.url";
    private static final String IN_MEMORY_H2 = "jdbc:h2:mem:";

    @Override
    public void onApplicationEvent(ApplicationEnvironmentPreparedEvent event) {
        verify(event.getEnvironment());
    }

    public void verify(Environment environment) {
        String databaseUrl = environment.getProperty(DATABASE_URL, "");
        if (databaseUrl.isBlank() || databaseUrl.startsWith(IN_MEMORY_H2)) {
            String profiles = Arrays.toString(environment.getActiveProfiles());
            throw new IllegalStateException("HomeApp needs a database that keeps the library; profiles " + profiles
                    + " give " + DATABASE_URL + "='" + databaseUrl
                    + "'. Check spring.profiles.active in %LOCALAPPDATA%\\HomeApp\\config.");
        }
    }
}
