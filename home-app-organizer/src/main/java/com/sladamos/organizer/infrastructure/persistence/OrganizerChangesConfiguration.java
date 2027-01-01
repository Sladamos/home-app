package com.sladamos.organizer.infrastructure.persistence;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class OrganizerChangesConfiguration {

    private static final String POSTGRESQL = "PostgreSQL";

    @Bean
    public OrganizerChanges organizerChanges(DataSource dataSource) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            String database = connection.getMetaData().getDatabaseProductName();
            if (POSTGRESQL.equals(database)) {
                return new CountedOrganizerChanges(new JdbcTemplate(dataSource));
            }
        }
        return new UncountedOrganizerChanges();
    }
}
