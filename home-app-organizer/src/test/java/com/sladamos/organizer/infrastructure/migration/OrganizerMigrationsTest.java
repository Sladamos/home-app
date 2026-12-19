package com.sladamos.organizer.infrastructure.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class OrganizerMigrationsTest {

    private final DataSource dataSource = new DriverManagerDataSource(
            "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
    private final JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);

    private void migrate() {
        new OrganizerMigrations(dataSource).afterPropertiesSet();
    }

    private Integer count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    @Test
    void createsItsOwnSchemaNextToTheTablesOfOtherModules() {
        jdbcTemplate.execute("CREATE TABLE book (id INTEGER)");

        migrate();

        assertThat(count("organizer.task")).isZero();
        assertThat(count("organizer.reminder_setting")).isEqualTo(1);
        assertThat(count("book")).isZero();
    }

    @Test
    void keepsChangedSettingsWhenStartedAgain() {
        migrate();
        jdbcTemplate.execute("UPDATE organizer.reminder_setting SET desktop_notices = FALSE");

        migrate();

        Boolean notices =
                jdbcTemplate.queryForObject("SELECT desktop_notices FROM organizer.reminder_setting", Boolean.class);
        assertThat(notices).isFalse();
    }

    @Test
    void leavesRemindersTheWayThePreviousReleaseReadsThem() {
        migrate();
        jdbcTemplate.execute("INSERT INTO organizer.task (id, title, description, recurrence, finished)"
                + " VALUES (RANDOM_UUID(), 'Added by the previous release', '', 'NONE', FALSE)");

        Boolean quiet = jdbcTemplate.queryForObject("SELECT quiet FROM organizer.reminder_setting", Boolean.class);
        assertThat(quiet).isTrue();
        assertThat(count("organizer.task WHERE remind_before_minutes IS NULL AND remind_every_minutes IS NULL"))
                .isEqualTo(1);
    }
}
