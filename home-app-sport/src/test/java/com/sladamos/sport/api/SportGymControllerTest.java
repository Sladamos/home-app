package com.sladamos.sport.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class SportGymControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;
    private String bench;
    private String plank;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbcTemplate.update("DELETE FROM sport.workout_set");
        jdbcTemplate.update("DELETE FROM sport.workout_exercise");
        jdbcTemplate.update("DELETE FROM sport.workout");
        jdbcTemplate.update("DELETE FROM sport.plan_exercise");
        jdbcTemplate.update("DELETE FROM sport.plan_day");
        jdbcTemplate.update("DELETE FROM sport.training_plan");
        jdbcTemplate.update("DELETE FROM sport.exercise");
        api = new SportApiClient(mockMvc);
        bench = api.addExercise("Wyciskanie leżąc", "WEIGHTED");
        plank = api.addExercise("Plank", "TIMED");
    }

    private void assertRefused(String path, String json, String messageKey) throws Exception {
        api.putJson(path, json)
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void keepsExercisesWithTheirKindSortedByName() throws Exception {
        String id = UUID.randomUUID().toString();

        api.putJson("/exercises/" + id, api.exercise(" Dipy ", "BODYWEIGHT"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Dipy"))
                .andExpect(jsonPath("$.kind").value("BODYWEIGHT"));
        api.patchJson("/exercises/" + id, "{\"kind\":\"WEIGHTED\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Dipy"))
                .andExpect(jsonPath("$.kind").value("WEIGHTED"));

        api.read("/exercises").andExpect(jsonPath("$[*].name", contains("Dipy", "Plank", "Wyciskanie leżąc")));
    }

    @Test
    void refusesAnExerciseWithoutANameOrWithATakenOne() throws Exception {
        String path = "/exercises/" + UUID.randomUUID();

        assertRefused(path, api.exercise(" ", "WEIGHTED"), "sport.validation.exerciseName");
        assertRefused(path, "{\"name\":\"Dipy\"}", "sport.validation.exerciseKind");
        assertRefused(path, api.exercise("plank", "TIMED"), "sport.exercise.nameTaken");
        api.putJson("/exercises/" + plank, api.exercise("PLANK", "TIMED")).andExpect(status().isOk());
    }

    @Test
    void removesOnlyAnExerciseNothingUses() throws Exception {
        String squat = api.addExercise("Przysiad", "WEIGHTED");
        api.addWorkout("2026-12-20", "Push", api.workoutExercise(bench, api.workoutSet(5, 72500)));
        api.addPlan("PPL", api.planDay("Nogi", "FRIDAY", api.planExercise(plank, 3, 60, 90)));

        api.remove("/exercises/" + squat).andExpect(status().isNoContent());
        api.remove("/exercises/" + squat).andExpect(status().isNoContent());
        api.remove("/exercises/" + bench)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.exercise.used"));
        api.remove("/exercises/" + plank)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.exercise.used"));
    }

    @Test
    void keepsAWorkoutWithItsExercisesAndSetsInOrder() throws Exception {
        String sets = api.workoutSet(5, 70000) + "," + api.workoutSet(5, 72500);
        String exercises = api.workoutExercise(bench, sets) + "," + api.workoutExercise(plank, api.workoutSet(60, 0));
        String id = UUID.randomUUID().toString();

        api.putJson("/workouts/" + id, api.workout("2026-12-20", " Push ", exercises))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Push"))
                .andExpect(jsonPath("$.durationSeconds").value(3600))
                .andExpect(jsonPath("$.exercises[*].exerciseId", contains(bench, plank)))
                .andExpect(jsonPath("$.exercises[0].sets[*].weightGrams", contains(70000, 72500)))
                .andExpect(jsonPath("$.exercises[1].sets[0].count").value(60));
        api.addWorkout("2026-12-22", "Pull", api.workoutExercise(bench, api.workoutSet(8, 60000)));

        api.read("/workouts").andExpect(jsonPath("$[*].name", contains("Pull", "Push")));
    }

    @Test
    void changesOnlyTheSentPartsOfAWorkoutAndForgetsItsDuration() throws Exception {
        String id = api.addWorkout("2026-12-20", "Push", api.workoutExercise(bench, api.workoutSet(5, 70000)));

        api.patchJson("/workouts/" + id, "{\"note\":\"ciężko\",\"durationSeconds\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.note").value("ciężko"))
                .andExpect(jsonPath("$.durationSeconds").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].sets[0].weightGrams").value(70000));
    }

    @Test
    void refusesAnIncompleteWorkout() throws Exception {
        String path = "/workouts/" + UUID.randomUUID();
        String one = api.workoutExercise(bench, api.workoutSet(5, 70000));
        String unknown = api.workoutExercise(UUID.randomUUID().toString(), api.workoutSet(5, 70000));

        assertRefused(path, api.workout("2026-12-20", " ", one), "sport.validation.workoutName");
        assertRefused(path, api.workout("2026-12-20", "Push", ""), "sport.validation.workoutExercises");
        assertRefused(
                path,
                api.workout("2026-12-20", "Push", api.workoutExercise(bench, "")),
                "sport.validation.workoutSets");
        assertRefused(
                path,
                api.workout("2026-12-20", "Push", api.workoutExercise(bench, api.workoutSet(0, 0))),
                "sport.validation.workoutSet");
        assertRefused(
                path,
                api.workout("2026-12-20", "Push", api.workoutExercise(bench, api.workoutSet(5, -1))),
                "sport.validation.workoutSet");
        assertRefused(path, api.workout("2026-12-20", "Push", unknown), "sport.exercise.unknown");
        assertRefused(path, "{\"name\":\"Push\",\"exercises\":[" + one + "]}", "sport.validation.workoutDay");
    }

    @Test
    void movesAWorkoutToTheTrashAndBack() throws Exception {
        String id = api.addWorkout("2026-12-20", "Push", api.workoutExercise(bench, api.workoutSet(5, 70000)));

        api.putEmpty("/workout-trash/" + id).andExpect(status().isNoContent());
        api.read("/workouts").andExpect(jsonPath("$", empty()));
        api.read("/workout-trash")
                .andExpect(jsonPath("$[0].name").value("Push"))
                .andExpect(jsonPath("$[0].purgedOn").exists());
        api.patchJson("/workouts/" + id, "{\"note\":\"x\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.entry.inTrash"));

        api.remove("/workout-trash/" + id).andExpect(status().isNoContent());
        api.read("/workouts").andExpect(jsonPath("$", hasSize(1)));
        api.putEmpty("/workout-trash/" + id).andExpect(status().isNoContent());
        api.remove("/workout-trash").andExpect(status().isNoContent());
        api.read("/workout-trash").andExpect(jsonPath("$", empty()));
    }

    @Test
    void keepsAPlanWithDaysAndMakesTheFirstOneActive() throws Exception {
        String push = api.planDay("Push", "MONDAY", api.planExercise(bench, 4, 5, 6));
        String legs = api.planDay("Nogi", "FRIDAY", api.planExercise(plank, 3, 60, 90));
        String first = UUID.randomUUID().toString();

        api.putJson("/plans/" + first, api.plan(" PPL ", push + "," + legs))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("PPL"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.days[*].name", contains("Push", "Nogi")))
                .andExpect(jsonPath("$.days[0].weekday").value("MONDAY"))
                .andExpect(jsonPath("$.days[0].exercises[0].sets").value(4))
                .andExpect(jsonPath("$.days[0].exercises[0].countFrom").value(5))
                .andExpect(jsonPath("$.days[0].exercises[0].countTo").value(6))
                .andExpect(jsonPath("$.days[0].exercises[0].weightStepGrams").value(2500));
        String second = api.addPlan("FBW", api.planDay("Całe ciało", "WEDNESDAY", api.planExercise(bench, 3, 8, 10)));

        api.read("/plans")
                .andExpect(jsonPath("$[?(@.id == '" + first + "')].active", contains(true)))
                .andExpect(jsonPath("$[?(@.id == '" + second + "')].active", contains(false)));
        api.patchJson("/plans/" + second, "{\"active\":true}").andExpect(status().isOk());
        api.read("/plans")
                .andExpect(jsonPath("$[?(@.id == '" + first + "')].active", contains(false)))
                .andExpect(jsonPath("$[?(@.id == '" + second + "')].active", contains(true)));
    }

    @Test
    void handsTheActivePlanOnWhenItIsRemoved() throws Exception {
        String first = api.addPlan("PPL", api.planDay("Push", "MONDAY", api.planExercise(bench, 4, 5, 6)));
        String second = api.addPlan("FBW", api.planDay("Całe ciało", "WEDNESDAY", api.planExercise(bench, 3, 8, 10)));

        api.remove("/plans/" + first).andExpect(status().isNoContent());
        api.remove("/plans/" + first).andExpect(status().isNoContent());

        api.read("/plans")
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void refusesAPlanThatDoesNotMakeSense() throws Exception {
        String path = "/plans/" + UUID.randomUUID();
        String day = api.planDay("Push", "MONDAY", api.planExercise(bench, 4, 5, 6));

        assertRefused(path, api.plan(" ", day), "sport.validation.planName");
        assertRefused(path, api.plan("PPL", ""), "sport.validation.planDays");
        assertRefused(path, api.plan("PPL", day + "," + day.replace("MONDAY", "TUESDAY")), "sport.validation.planDays");
        assertRefused(path, api.plan("PPL", api.planDay(" ", "MONDAY", "")), "sport.validation.planDayName");
        assertRefused(path, api.plan("PPL", "{\"name\":\"Push\",\"exercises\":[]}"), "sport.validation.planWeekday");
        assertRefused(
                path,
                api.plan("PPL", api.planDay("Push", "MONDAY", api.planExercise(bench, 0, 5, 6))),
                "sport.validation.planTarget");
        assertRefused(
                path,
                api.plan("PPL", api.planDay("Push", "MONDAY", api.planExercise(bench, 3, 8, 6))),
                "sport.validation.planTarget");
        assertRefused(
                path,
                api.plan(
                        "PPL",
                        api.planDay(
                                "Push",
                                "MONDAY",
                                api.planExercise(UUID.randomUUID().toString(), 3, 5, 6))),
                "sport.exercise.unknown");
    }
}
