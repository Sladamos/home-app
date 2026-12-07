package com.sladamos.finance;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class FinanceMigrationsPostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private PGSimpleDataSource dataSource() {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setUrl(POSTGRES.getJdbcUrl());
        dataSource.setUser(POSTGRES.getUsername());
        dataSource.setPassword(POSTGRES.getPassword());
        return dataSource;
    }

    @Test
    void createsTheFinanceSchemaOnPostgres() throws Exception {
        PGSimpleDataSource dataSource = dataSource();

        new FinanceMigrations(dataSource).afterPropertiesSet();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        List<String> schemas = jdbcTemplate.queryForList(
                "SELECT schema_name FROM information_schema.schemata WHERE schema_name = 'finance'", String.class);
        assertThat(schemas).containsExactly("finance");
    }

    @Test
    void runsTwiceWithoutChangingAnything() throws Exception {
        PGSimpleDataSource dataSource = dataSource();
        new FinanceMigrations(dataSource).afterPropertiesSet();

        new FinanceMigrations(dataSource).afterPropertiesSet();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Integer applied =
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM flyway_finance_history WHERE success", Integer.class);
        assertThat(applied).isEqualTo(1);
    }
}
