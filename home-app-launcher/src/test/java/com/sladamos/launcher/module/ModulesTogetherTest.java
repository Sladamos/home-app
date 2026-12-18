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

        assertThat(libraryVersion).isEqualTo("22");
    }

    @Test
    void migratesFinanceIntoItsOwnSchemaNextToTheLibrary() {
        Integer accounts = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM finance.account", Integer.class);
        List<String> histories = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE LOWER(table_name) LIKE 'flyway%'",
                String.class);

        assertThat(accounts).isEqualTo(2);
        assertThat(histories)
                .containsExactlyInAnyOrder(
                        "flyway_books_history", "flyway_finance_history", "flyway_organizer_history");
    }

    @Test
    void migratesTheOrganizerIntoItsOwnSchemaNextToTheOthers() {
        Integer settings =
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM organizer.reminder_setting", Integer.class);

        assertThat(settings).isEqualTo(1);
    }

    @Test
    void keepsNoSharedMigrationHistory() {
        List<String> sharedHistory = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE LOWER(table_name) = 'flyway_schema_history'",
                String.class);

        assertThat(sharedHistory).isEmpty();
    }
}
