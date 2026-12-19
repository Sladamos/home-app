package com.sladamos.organizer.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.homeapp.HomeApp;
import com.sladamos.organizer.application.task.OrganizerHistoryService;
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
class OrganizerHistoryControllerTest {

    private static final String FORGET = "{\"forgotten\":true}";
    private static final String REMEMBER = "{\"forgotten\":false}";
    private static final String EVERY_WEEK = "\"everyCount\":1,\"everyUnit\":\"WEEK\"";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OrganizerHistoryService organizerHistoryService;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.task");
        api = new OrganizerApiClient(mockMvc);
    }

    @Test
    void forgetsACompletionAndBringsItBack() throws Exception {
        String taskId = flowers();
        String path = done(taskId, "2026-12-12");

        api.patchJson(path, FORGET)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.forgotten").value(true));
        api.read("/completions").andExpect(jsonPath("$[0].forgotten").value(true));

        api.patchJson(path, REMEMBER).andExpect(status().isOk());
        api.read("/completions").andExpect(jsonPath("$[0].forgotten").value(false));
    }

    @Test
    void leavesTheTaskAsItWasWhenACompletionIsForgotten() throws Exception {
        String taskId = flowers();
        String path = done(taskId, "2026-12-12");

        api.patchJson(path, FORGET);
        api.patchJson(path, FORGET).andExpect(status().isOk());

        api.read("/tasks")
                .andExpect(jsonPath("$[0].due.date").value("2026-12-19"))
                .andExpect(jsonPath("$[0].finished").value(false));
    }

    @Test
    void refusesToForgetWhatIsNotThere() throws Exception {
        String taskId = flowers();
        String path = done(taskId, "2026-12-12");
        String elsewhere = path.replace(taskId, UUID.randomUUID().toString());

        api.patchJson("/tasks/" + taskId + "/completions/" + UUID.randomUUID(), FORGET)
                .andExpect(status().isNotFound());
        api.patchJson(elsewhere, FORGET).andExpect(status().isNotFound());
        api.patchJson(path, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.forgotten"));
    }

    @Test
    void removesForgottenCompletionsForGoodTheNextDay() throws Exception {
        String taskId = flowers();
        String older = done(taskId, "2026-12-12");
        String newest = done(taskId, "2026-12-19");
        api.patchJson(older, FORGET);
        api.patchJson(newest, FORGET);

        organizerHistoryService.purgeForgotten();
        api.read("/completions").andExpect(jsonPath("$", hasSize(2)));

        jdbcTemplate.update("UPDATE organizer.task_completion SET forgotten_on = DATE '2026-01-01'");
        organizerHistoryService.purgeForgotten();

        api.read("/completions")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].doneOn").value("2026-12-19"))
                .andExpect(jsonPath("$[0].forgotten").value(true));
        api.read("/tasks").andExpect(jsonPath("$[0].due.date").value("2026-12-26"));
    }

    @Test
    void removesAFinishedTaskWithItsOnlyCompletion() throws Exception {
        String taskId = api.addTask(api.oneOff("Paczka", "2026-12-10"));
        api.patchJson(done(taskId, "2026-12-10"), FORGET);
        jdbcTemplate.update("UPDATE organizer.task_completion SET forgotten_on = DATE '2026-01-01'");

        organizerHistoryService.purgeForgotten();

        api.read("/tasks").andExpect(jsonPath("$", hasSize(0)));
        api.read("/completions").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void keepsAFinishedTaskThatHasOlderCompletions() throws Exception {
        String taskId = flowers();
        done(taskId, "2026-12-12");
        api.putJson("/tasks/" + taskId, api.oneOff("Kwiaty", "2026-12-19"));
        api.patchJson(done(taskId, "2026-12-19"), FORGET);
        jdbcTemplate.update(
                "UPDATE organizer.task_completion SET forgotten_on = DATE '2026-01-01' WHERE forgotten_on IS NOT NULL");

        organizerHistoryService.purgeForgotten();

        api.read("/completions")
                .andExpect(jsonPath("$[*].doneOn", contains("2026-12-19", "2026-12-12")))
                .andExpect(jsonPath("$[1].forgotten").value(false));
    }

    @Test
    void clearsTheHistoryBeforeADay() throws Exception {
        String flowers = flowers();
        done(flowers, "2026-11-01");
        done(flowers, "2026-11-15");
        done(flowers, "2026-11-20");
        done(api.addTask(api.oneOff("Paczka", "2026-11-03")), "2026-11-03");
        done(api.addTask(api.oneOff("Kurtka", "2026-11-15")), "2026-11-15");

        api.remove("/completions?doneBefore=2026-11-15").andExpect(status().isNoContent());

        api.read("/completions")
                .andExpect(jsonPath("$[*].doneOn", contains("2026-11-20", "2026-11-15", "2026-11-15")));
        api.read("/tasks").andExpect(jsonPath("$[*].title", contains("Kwiaty", "Kurtka")));
    }

    @Test
    void remembersWhenARepeatingTaskWasLastDoneAfterClearingEverything() throws Exception {
        String flowers = flowers();
        done(flowers, "2026-11-01");
        done(flowers, "2026-11-15");

        api.remove("/completions?doneBefore=2027-01-01").andExpect(status().isNoContent());

        api.read("/completions")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].doneOn").value("2026-11-15"))
                .andExpect(jsonPath("$[0].forgotten").value(true));
    }

    @Test
    void leavesTheHistoryOfTasksInTheTrash() throws Exception {
        String flowers = flowers();
        done(flowers, "2026-11-01");
        done(flowers, "2026-11-15");
        api.trash(flowers);

        api.remove("/completions?doneBefore=2027-01-01").andExpect(status().isNoContent());
        api.restoreFromTrash(flowers);

        api.read("/completions")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].forgotten").value(false));
    }

    @Test
    void clearsNothingWithoutADay() throws Exception {
        done(flowers(), "2026-11-01");

        api.remove("/completions").andExpect(status().isBadRequest());
        api.remove("/completions?doneBefore=kiedys").andExpect(status().isBadRequest());

        api.read("/completions").andExpect(jsonPath("$", hasSize(1)));
    }

    private String flowers() throws Exception {
        return api.addTask(api.recurring("Kwiaty", "2026-12-12", "FIXED", EVERY_WEEK));
    }

    private String done(String taskId, String day) throws Exception {
        String path = "/tasks/" + taskId + "/completions/" + UUID.randomUUID();
        api.putJson(path, api.completion(day, "SCHEDULE")).andExpect(status().isCreated());
        return path;
    }
}
