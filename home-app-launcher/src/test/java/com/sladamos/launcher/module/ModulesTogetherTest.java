package com.sladamos.launcher.module;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.core.backup.application.WholeBackupService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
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

    @Autowired
    private WholeBackupService wholeBackupService;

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
                        "flyway_books_history",
                        "flyway_finance_history",
                        "flyway_organizer_history",
                        "flyway_sport_history",
                        "flyway_trips_history");
    }

    @Test
    void migratesTheOrganizerIntoItsOwnSchemaNextToTheOthers() {
        Integer settings =
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM organizer.reminder_setting", Integer.class);

        assertThat(settings).isEqualTo(1);
    }

    @Test
    void migratesSportIntoItsOwnSchemaNextToTheOthers() {
        Integer swims = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sport.swim", Integer.class);

        assertThat(swims).isZero();
    }

    @Test
    void migratesTripsIntoItsOwnSchemaNextToTheOthers() {
        Integer trips = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM trips.trip", Integer.class);

        assertThat(trips).isZero();
    }

    @Test
    void backsUpEveryModuleIntoOneFile() throws IOException {
        ModuleBackupFile backup = wholeBackupService.create();

        List<String> names = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(backup.content()))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                names.add(entry.getName());
            }
        }
        assertThat(names).hasSize(5);
        assertThat(names.get(0)).matches("books-.*\\.zip");
        assertThat(names.get(1)).matches("finance-.*\\.json");
        assertThat(names.get(2)).matches("organizer-.*\\.zip");
        assertThat(names.get(3)).matches("sport-.*\\.zip");
        assertThat(names.get(4)).matches("trips-.*\\.zip");
    }

    @Test
    void keepsNoSharedMigrationHistory() {
        List<String> sharedHistory = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE LOWER(table_name) = 'flyway_schema_history'",
                String.class);

        assertThat(sharedHistory).isEmpty();
    }
}
