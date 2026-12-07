package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(
        classes = HomeApp.class,
        properties = {
            "spring.datasource.url=jdbc:h2:mem:together;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "logging.file.name=target/test-logs/together.log"
        })
class ModulesTogetherTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migratesTheLibraryAsBeforeWhenFinanceIsInstalledToo() {
        String libraryVersion = jdbcTemplate.queryForObject(
                "SELECT MAX(CAST(\"version\" AS INT)) FROM \"flyway_books_history\" WHERE \"success\" = TRUE",
                String.class);

        assertThat(libraryVersion).isEqualTo("19");
    }

    @Test
    void migratesFinanceIntoItsOwnSchemaNextToTheLibrary() {
        List<String> financeHistory = jdbcTemplate.queryForList(
                "SELECT \"version\" FROM \"flyway_finance_history\" WHERE \"success\" = TRUE", String.class);
        List<String> schemas = jdbcTemplate.queryForList(
                "SELECT schema_name FROM information_schema.schemata WHERE LOWER(schema_name) = 'finance'",
                String.class);

        assertThat(financeHistory).contains("1");
        assertThat(schemas).hasSize(1);
    }

    @Test
    void keepsNoSharedMigrationHistory() {
        List<String> sharedHistory = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE LOWER(table_name) = 'flyway_schema_history'",
                String.class);

        assertThat(sharedHistory).isEmpty();
    }
}
