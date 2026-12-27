package com.sladamos.sport.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class SportBackupControllerTest {

    private static final Path BACKUP_FOLDER = Path.of("target", "test-backups");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() {
        List.of(
                        "setting",
                        "logbook_entry",
                        "cruise_waypoint",
                        "cruise",
                        "trip",
                        "route",
                        "workout_set",
                        "workout_exercise",
                        "workout",
                        "plan_exercise",
                        "plan_day",
                        "training_plan",
                        "exercise")
                .forEach(table -> jdbcTemplate.update("DELETE FROM sport." + table));
        jdbcTemplate.update("DELETE FROM sport.swim");
        jdbcTemplate.update("DELETE FROM sport.weight");
        jdbcTemplate.update("DELETE FROM sport.blood_pressure");
        api = new SportApiClient(mockMvc);
    }

    @Test
    void downloadsOneZipWithTheContents() throws Exception {
        api.addSwim("2026-12-01", 1000);

        mockMvc.perform(get("/api/sport/backup"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().string("Content-Disposition", startsWith("attachment; filename=\"sport-")));
        byte[] backup = api.download();

        assertThat(entriesOf(backup)).containsExactly("contents.json");
    }

    @Test
    void bringsBackEverythingIncludingTheTrash() throws Exception {
        api.addSwim("2026-12-01", 1000);
        String trashed = api.addSwim("2026-12-02", 1200);
        api.putEmpty("/swim-trash/" + trashed);
        api.addWeight("2026-12-01", 85400);
        api.addBloodPressure("2026-12-20T07:30:00", 128, 82);
        byte[] backup = api.download();
        api.remove("/swim-trash");
        api.addWeight("2026-12-05", 84000);

        api.restore(backup).andExpect(status().isNoContent());

        api.read("/swims").andExpect(jsonPath("$[*].day", contains("2026-12-01")));
        api.read("/swim-trash").andExpect(jsonPath("$[*].id", contains(trashed)));
        api.read("/weights").andExpect(jsonPath("$[*].grams", contains(85400)));
        api.read("/blood-pressures").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void bringsTheGymBackWithPlansWorkoutsAndTheirTrash() throws Exception {
        String bench = api.addExercise("Wyciskanie leżąc", "WEIGHTED");
        String plank = api.addExercise("Plank", "TIMED");
        String push = api.planDay("Push", "MONDAY", api.planExercise(bench, 4, 5, 6));
        String legs = api.planDay("Nogi", "FRIDAY", api.planExercise(plank, 3, 60, 90));
        api.addPlan("PPL", push + "," + legs);
        String sets = api.workoutSet(5, 70000) + "," + api.workoutSet(5, 72500);
        api.addWorkout(
                "2026-12-20",
                "Push",
                api.workoutExercise(bench, sets) + "," + api.workoutExercise(plank, api.workoutSet(60, 0)));
        String trashed = api.addWorkout("2026-12-22", "Nogi", api.workoutExercise(plank, api.workoutSet(90, 0)));
        api.putEmpty("/workout-trash/" + trashed);
        List<String> before =
                List.of(readBody("/exercises"), readBody("/plans"), readBody("/workouts"), readBody("/workout-trash"));
        byte[] backup = api.download();
        api.remove("/workout-trash");
        api.addExercise("Dipy", "BODYWEIGHT");

        api.inspect(backup)
                .andExpect(jsonPath("$.exercises").value(2))
                .andExpect(jsonPath("$.plans").value(1))
                .andExpect(jsonPath("$.workouts").value(2));
        api.restore(backup).andExpect(status().isNoContent());

        List<String> after =
                List.of(readBody("/exercises"), readBody("/plans"), readBody("/workouts"), readBody("/workout-trash"));
        assertThat(after).isEqualTo(before);
    }

    @Test
    void bringsCruisesBackWithTheirPointsLogbookAndTrash() throws Exception {
        String kept = api.addCruise("Bałtyk", "2026-07-04");
        api.putJson(
                "/cruises/" + kept + "/logbook/" + UUID.randomUUID(),
                api.logbookEntry("2026-07-04T08:00:00", "Wyjście"));
        String trashed = api.addCruise("Chorwacja", "2026-09-12");
        api.putEmpty("/cruise-trash/" + trashed);
        List<String> before = List.of(readBody("/cruises"), readBody("/cruise-trash"));
        byte[] backup = api.download();
        api.remove("/cruise-trash");
        api.addCruise("Mazury", "2027-05-01");

        api.inspect(backup).andExpect(jsonPath("$.cruises").value(2));
        api.restore(backup).andExpect(status().isNoContent());

        List<String> after = List.of(readBody("/cruises"), readBody("/cruise-trash"));
        assertThat(after).isEqualTo(before);
    }

    @Test
    void bringsTheChessComLoginBack() throws Exception {
        api.putJson("/chess-account", "{\"login\":\"Ola\"}");
        byte[] backup = api.download();
        api.remove("/chess-account");

        api.restore(backup).andExpect(status().isNoContent());

        api.read("/chess-account").andExpect(jsonPath("$.login").value("Ola"));
    }

    @Test
    void loadsABackupMadeBeforeTheGym() throws Exception {
        api.addExercise("Dipy", "BODYWEIGHT");
        String contents = "{\"formatVersion\":1,\"createdAt\":\"2026-12-20T10:00:00Z\",\"swims\":[],"
                + "\"weights\":[],\"bloodPressures\":[]}";

        api.restore(zipWith("contents.json", contents)).andExpect(status().isNoContent());

        api.read("/exercises").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesABackupWithAWorkoutOfAnUnknownExercise() throws Exception {
        String workout = "{\"id\":\"8d4c3d0e-36d4-4b0e-9b5a-0d0f3d9d3a11\",\"day\":\"2026-12-01\",\"name\":\"Push\","
                + "\"note\":\"\",\"exercises\":[{\"exerciseId\":\"9d4c3d0e-36d4-4b0e-9b5a-0d0f3d9d3a11\","
                + "\"sets\":[{\"count\":5,\"weightGrams\":70000}]}]}";
        String contents = "{\"formatVersion\":1,\"createdAt\":\"2026-12-20T10:00:00Z\",\"swims\":[],"
                + "\"weights\":[],\"bloodPressures\":[],\"exercises\":[],\"plans\":[],\"workouts\":[" + workout + "]}";

        api.restore(zipWith("contents.json", contents))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.backup.format"));
    }

    @Test
    void bringsBackRoutesTripsAndTheirTrackFiles() throws Exception {
        String route = api.addRoute("HIKE", "Giewont");
        String trip = api.addTrip("RIDE", "2026-08-14");
        api.putEmpty("/trip-trash/" + trip);
        List<String> before = List.of(readBody("/routes"), readBody("/trips"), readBody("/trip-trash"));
        byte[] backup = api.download();
        String tripTrack = jdbcTemplate.queryForObject(
                "SELECT CAST(track_id AS VARCHAR) FROM sport.trip WHERE id = CAST(? AS UUID)", String.class, trip);
        String points = readBody("/tracks/" + tripTrack + "/points");
        api.remove("/trip-trash");
        api.putEmpty("/route-trash/" + route);
        api.addRoute("RIDE", "Velo Dunajec");
        Files.deleteIfExists(Path.of("target", "test-sport-files", "tracks", tripTrack + ".gpx"));

        assertThat(entriesOf(backup))
                .contains("contents.json", "tracks/" + tripTrack + ".gpx")
                .hasSize(3);
        api.inspect(backup)
                .andExpect(jsonPath("$.routes").value(1))
                .andExpect(jsonPath("$.trips").value(1));
        api.restore(backup).andExpect(status().isNoContent());

        List<String> after = List.of(readBody("/routes"), readBody("/trips"), readBody("/trip-trash"));
        assertThat(after).isEqualTo(before);
        assertThat(readBody("/tracks/" + tripTrack + "/points")).isEqualTo(points);
    }

    @Test
    void refusesABackupWhoseTrackHasNoFile() throws Exception {
        api.addRoute("HIKE", "Giewont");
        byte[] backup = api.download();
        String contents = contentsOf(backup);

        api.restore(zipWith("contents.json", contents))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.backup.format"));

        api.read("/routes").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void loadsABackupMadeBeforeTheMountains() throws Exception {
        api.addRoute("HIKE", "Giewont");
        String contents = "{\"formatVersion\":1,\"createdAt\":\"2026-12-20T10:00:00Z\",\"swims\":[],"
                + "\"weights\":[],\"bloodPressures\":[],\"exercises\":[],\"plans\":[],\"workouts\":[]}";

        api.restore(zipWith("contents.json", contents)).andExpect(status().isNoContent());

        api.read("/routes").andExpect(jsonPath("$", hasSize(0)));
    }

    private String readBody(String path) throws Exception {
        return api.read(path).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void keepsWhatWasThereBeforeRestoring() throws Exception {
        api.addWeight("2026-12-01", 85400);
        byte[] backup = api.download();
        api.addWeight("2026-12-02", 84321);

        api.restore(backup).andExpect(status().isNoContent());

        assertThat(contentsOf(newestBackupInFolder())).contains("84321");
    }

    @Test
    void tellsWhatABackupHoldsWithoutChangingAnything() throws Exception {
        api.addSwim("2026-12-01", 1000);
        api.addWeight("2026-12-01", 85400);
        api.addWeight("2026-12-02", 85000);
        byte[] backup = api.download();
        api.addBloodPressure("2026-12-20T07:30:00", 128, 82);

        api.inspect(backup)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.swims").value(1))
                .andExpect(jsonPath("$.weights").value(2))
                .andExpect(jsonPath("$.bloodPressures").value(0))
                .andExpect(jsonPath("$.createdAt").exists());

        api.read("/blood-pressures").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusesAFileThatIsNoBackupOfSport() throws Exception {
        api.addWeight("2026-12-01", 85400);

        api.restore("nie zip".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.backup.format"));
        api.restore(zipWith("contents.json", "{\"formatVersion\":99}"))
                .andExpect(jsonPath("$.messageKey").value("sport.backup.format"));
        api.restore(zipWith("other.json", "{}")).andExpect(status().isUnprocessableContent());
        api.inspect(zipWith(
                        "contents.json",
                        "{\"formatVersion\":1,\"createdAt\":\"2026-12-20T10:00:00Z\",\"swims\":[],\"weights\":"
                                + "[{\"id\":\"8d4c3d0e-36d4-4b0e-9b5a-0d0f3d9d3a11\",\"day\":\"2026-12-01\","
                                + "\"grams\":1}],\"bloodPressures\":[]}"))
                .andExpect(status().isUnprocessableContent());

        api.read("/weights").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusesABackupWithTwoWeightsOnOneDay() throws Exception {
        String weight = "{\"id\":\"%s\",\"day\":\"2026-12-01\",\"grams\":85000,\"trashedOn\":null}";
        String contents = "{\"formatVersion\":1,\"createdAt\":\"2026-12-20T10:00:00Z\",\"swims\":[],\"weights\":["
                + weight.formatted("8d4c3d0e-36d4-4b0e-9b5a-0d0f3d9d3a11") + ","
                + weight.formatted("9d4c3d0e-36d4-4b0e-9b5a-0d0f3d9d3a11") + "],\"bloodPressures\":[]}";

        api.restore(zipWith("contents.json", contents)).andExpect(status().isUnprocessableContent());
    }

    private byte[] newestBackupInFolder() throws IOException {
        try (Stream<Path> files = Files.list(BACKUP_FOLDER)) {
            Path newest = files.filter(file -> file.getFileName().toString().startsWith("sport-"))
                    .max(Comparator.comparing(Path::getFileName))
                    .orElseThrow();
            return Files.readAllBytes(newest);
        }
    }

    private String contentsOf(byte[] zip) throws IOException {
        try (ZipInputStream input = new ZipInputStream(new ByteArrayInputStream(zip))) {
            input.getNextEntry();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private List<String> entriesOf(byte[] zip) throws IOException {
        List<String> names = new ArrayList<>();
        try (ZipInputStream input = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = input.getNextEntry(); entry != null; entry = input.getNextEntry()) {
                names.add(entry.getName());
            }
        }
        return names;
    }

    private byte[] zipWith(String name, String content) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry(name));
            zip.write(content.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }
}
