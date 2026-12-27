package com.sladamos.sport.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import java.nio.file.Files;
import java.nio.file.Path;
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
        jdbcTemplate.update("DELETE FROM sport.logbook_entry");
        jdbcTemplate.update("DELETE FROM sport.cruise_waypoint");
        jdbcTemplate.update("DELETE FROM sport.cruise");
        jdbcTemplate.update("DELETE FROM sport.trip");
        jdbcTemplate.update("DELETE FROM sport.route");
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

    @Test
    void removesRoutesAndTripsAfter30DaysAndTracksNothingUsesAfterADay() throws Exception {
        LocalDate today = LocalDate.now();
        String used = trackStoredOn(today.minusDays(5));
        String forgotten = trackStoredOn(today.minusDays(2));
        String fresh = trackStoredOn(today);
        String ofExpiredRoute = trackStoredOn(today.minusDays(40));
        String expiredRoute = routeTrashedOn(ofExpiredRoute, today.minusDays(30));
        tripFollowing(used, expiredRoute);
        String waitingRoute = routeTrashedOn(used, today.minusDays(29));

        sportMaintenanceScheduler.runMaintenance();

        assertThat(ids("sport.route")).containsExactly(waitingRoute);
        assertThat(jdbcTemplate.queryForList("SELECT CAST(route_id AS VARCHAR) FROM sport.trip", String.class))
                .containsOnlyNulls();
        assertThat(ids("sport.track")).contains(used, fresh).doesNotContain(forgotten, ofExpiredRoute);
        assertThat(Files.exists(trackFile(forgotten))).isFalse();
        assertThat(Files.exists(trackFile(used))).isTrue();
    }

    @Test
    void removesCruisesWithTheirLogbookAfter30DaysInTheTrash() {
        LocalDate today = LocalDate.now();
        String expired = cruiseTrashedOn(today.minusDays(30));
        String waiting = cruiseTrashedOn(today.minusDays(29));

        sportMaintenanceScheduler.runMaintenance();

        assertThat(ids("sport.cruise")).containsExactly(waiting).doesNotContain(expired);
        assertThat(jdbcTemplate.queryForList(
                        "SELECT CAST(cruise_id AS VARCHAR) FROM sport.logbook_entry", String.class))
                .containsExactly(waiting);
    }

    private String cruiseTrashedOn(LocalDate day) {
        String id = UUID.randomUUID().toString();
        jdbcTemplate.update(
                "INSERT INTO sport.cruise (id, name, starts_on, ends_on, yacht, crew_role, skipper, crew, trashed_on)"
                        + " VALUES (CAST(? AS UUID), 'Bałtyk', DATE '2026-07-04', DATE '2026-07-10', '', 'CREW', '', '', ?)",
                id,
                day);
        jdbcTemplate.update(
                "INSERT INTO sport.logbook_entry (id, cruise_id, written_at, wind_force, wind_direction, entry_text)"
                        + " VALUES (CAST(? AS UUID), CAST(? AS UUID), TIMESTAMP '2026-07-04 08:00:00', 4, 'W', 'Wyjście')",
                UUID.randomUUID().toString(),
                id);
        return id;
    }

    private Path trackFile(String id) {
        return Path.of("target", "test-sport-files", "tracks", id + ".gpx");
    }

    private String trackStoredOn(LocalDate day) throws Exception {
        String id = UUID.randomUUID().toString();
        Files.createDirectories(trackFile(id).getParent());
        Files.writeString(trackFile(id), "<gpx/>");
        jdbcTemplate.update(
                "INSERT INTO sport.track (id, stored_on, distance_metres, climb_metres, descent_metres, south, west,"
                        + " north, east) VALUES (CAST(? AS UUID), ?, 1000, 0, 0, 49, 19, 49.1, 19.1)",
                id,
                day);
        return id;
    }

    private String routeTrashedOn(String track, LocalDate day) {
        String id = UUID.randomUUID().toString();
        jdbcTemplate.update(
                "INSERT INTO sport.route (id, kind, name, region, note, track_id, trashed_on)"
                        + " VALUES (CAST(? AS UUID), 'HIKE', 'Giewont', '', '', CAST(? AS UUID), ?)",
                id,
                track,
                day);
        return id;
    }

    private void tripFollowing(String track, String route) {
        jdbcTemplate.update(
                "INSERT INTO sport.trip (id, kind, name, done_on, note, track_id, route_id)"
                        + " VALUES (CAST(? AS UUID), 'HIKE', 'Giewont', DATE '2026-08-14', '', CAST(? AS UUID),"
                        + " CAST(? AS UUID))",
                UUID.randomUUID().toString(),
                track,
                route);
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
