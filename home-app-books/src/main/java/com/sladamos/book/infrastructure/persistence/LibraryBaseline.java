package com.sladamos.book.infrastructure.persistence;

import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LibraryBaseline implements FlywayConfigurationCustomizer {

    private static final String LIBRARY_TABLES = "SELECT COUNT(*) FROM information_schema.tables"
            + " WHERE table_schema = current_schema AND LOWER(table_name) = 'author'";

    @Override
    public void customize(FluentConfiguration configuration) {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(configuration.getDataSource());
        Integer libraryTables = jdbcTemplate.queryForObject(LIBRARY_TABLES, Integer.class);
        boolean libraryExists = libraryTables != null && libraryTables > 0;
        configuration.baselineVersion(libraryExists ? "1" : "0");
    }
}
