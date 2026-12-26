package com.sladamos.sport.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(classes = HomeApp.class)
class SportMaintenanceSchedulerTest {

    @Autowired
    private SportMaintenanceScheduler sportMaintenanceScheduler;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM sport.swim");
        jdbcTemplate.update("DELETE FROM sport.weight");
        jdbcTemplate.update("DELETE FROM sport.blood_pressure");
    }

    @Test
    void removesForGoodWhatWaitedInTheTrashFor30Days() {
        LocalDate today = LocalDate.now();
        String expired = swimTrashedOn(today.minusDays(30));
        String waiting = swimTrashedOn(today.minusDays(29));
        weightTrashedOn(today.minusDays(31));
        bloodPressureTrashedOn(today.minusDays(30));

        sportMaintenanceScheduler.runMaintenance();

        assertThat(ids("sport.swim")).containsExactly(waiting).doesNotContain(expired);
        assertThat(ids("sport.weight")).isEmpty();
        assertThat(ids("sport.blood_pressure")).isEmpty();
    }

    private List<String> ids(String table) {
        return jdbcTemplate.queryForList("SELECT CAST(id AS VARCHAR) FROM " + table, String.class);
    }

    private String swimTrashedOn(LocalDate day) {
        String id = UUID.randomUUID().toString();
        jdbcTemplate.update(
                "INSERT INTO sport.swim (id, swum_on, place, distance_metres, duration_seconds, style, note,"
                        + " trashed_on) VALUES (CAST(? AS UUID), DATE '2026-11-01', '', 1000, 1800, 'MIXED', '', ?)",
                id,
                day);
        return id;
    }

    private void weightTrashedOn(LocalDate day) {
        jdbcTemplate.update(
                "INSERT INTO sport.weight (id, measured_on, weight_grams, trashed_on)"
                        + " VALUES (CAST(? AS UUID), DATE '2026-11-01', 85000, ?)",
                UUID.randomUUID().toString(),
                day);
    }

    private void bloodPressureTrashedOn(LocalDate day) {
        jdbcTemplate.update(
                "INSERT INTO sport.blood_pressure (id, measured_at, systolic, diastolic, trashed_on)"
                        + " VALUES (CAST(? AS UUID), TIMESTAMP '2026-11-01 07:00:00', 120, 80, ?)",
                UUID.randomUUID().toString(),
                day);
    }
}
