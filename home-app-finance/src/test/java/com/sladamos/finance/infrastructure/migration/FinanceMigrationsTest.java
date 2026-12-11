package com.sladamos.finance.infrastructure.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class FinanceMigrationsTest {

    private final DataSource dataSource = new DriverManagerDataSource(
            "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
    private final JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

    private void migrate() {
        new FinanceMigrations(dataSource).afterPropertiesSet();
    }

    private Integer count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void createsItsOwnSchemaWithTheStartingData() {
        migrate();

        assertThat(count("finance.account")).isEqualTo(2);
        assertThat(count("finance.expense_kind")).isEqualTo(12);
        assertThat(count("finance.operation")).isZero();
    }

    @Test
    void migratesNextToTheTablesOfTheLibrary() {
        jdbcTemplate.execute("CREATE TABLE book (id INTEGER)");

        migrate();

        assertThat(count("finance.account")).isEqualTo(2);
        assertThat(count("book")).isZero();
    }

    @Test
    void bringsNothingBackWhenStartedAgain() {
        migrate();
        jdbcTemplate.execute("DELETE FROM finance.expense_kind");

        migrate();

        assertThat(count("finance.expense_kind")).isZero();
    }
}
