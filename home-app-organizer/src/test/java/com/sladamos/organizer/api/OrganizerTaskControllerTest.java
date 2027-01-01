package com.sladamos.organizer.api;

import static org.hamcrest.Matchers.hasSize;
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
class OrganizerTaskControllerTest {

    private static final String EVERY_TWO_MONTHS = "\"everyCount\":2,\"everyUnit\":\"MONTH\"";
    private static final String EVERY_TEN_DAYS = "\"everyCount\":10,\"everyUnit\":\"DAY\"";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.task");
        api = new OrganizerApiClient(mockMvc);
    }

    @Test
    void addsATaskWithTheIdSentByTheClient() throws Exception {
        String id = UUID.randomUUID().toString();
        String json = "{\"title\":\" Odebrać paczkę \",\"description\":\"Paczkomat WAW01\","
                + "\"due\":{\"date\":\"2026-12-17\",\"time\":\"18:00\"},\"recurrence\":{\"kind\":\"NONE\"},"
                + "\"reminder\":{\"beforeCount\":1,\"beforeUnit\":\"DAY\",\"repeatEveryDays\":1}}";

        api.putJson("/tasks/" + id, json)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Odebrać paczkę"))
                .andExpect(jsonPath("$.description").value("Paczkomat WAW01"))
                .andExpect(jsonPath("$.due.date").value("2026-12-17"))
                .andExpect(jsonPath("$.due.time").value("18:00:00"))
                .andExpect(jsonPath("$.recurrence.kind").value("NONE"))
                .andExpect(jsonPath("$.reminder.beforeCount").value(1))
                .andExpect(jsonPath("$.reminder.beforeUnit").value("DAY"))
                .andExpect(jsonPath("$.reminder.repeatEveryDays").value(1))
                .andExpect(jsonPath("$.finished").value(false));
    }

    @Test
    void replacesATaskSentAgain() throws Exception {
        String id = api.addTask(api.oneOff("Kupić prezent", "2026-12-20"));

        api.putJson("/tasks/" + id, api.oneOff("Kupić prezent dla mamy", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Kupić prezent dla mamy"))
                .andExpect(jsonPath("$.due").isEmpty());
        api.read("/tasks").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void listsTasksInTheOrderTheyWereAdded() throws Exception {
        api.addTask(api.oneOff("Pierwsze", null));
        api.addTask(api.oneOff("Drugie", "2026-12-01"));
        api.addTask(api.oneOff("Trzecie", null));

        api.read("/tasks")
                .andExpect(jsonPath("$[0].title").value("Pierwsze"))
                .andExpect(jsonPath("$[1].title").value("Drugie"))
                .andExpect(jsonPath("$[2].title").value("Trzecie"));
    }

    @Test
    void refusesATaskWithoutATitle() throws Exception {
        api.putJson("/tasks/" + UUID.randomUUID(), api.oneOff(" ", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.title"));
    }

    @Test
    void refusesAnHourWithoutADay() throws Exception {
        String json = "{\"title\":\"Dentysta\",\"due\":{\"time\":\"10:30\"},\"recurrence\":{\"kind\":\"NONE\"}}";

        api.putJson("/tasks/" + UUID.randomUUID(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.due"));
    }

    @Test
    void refusesARecurrenceWithoutHowOften() throws Exception {
        String json = "{\"title\":\"Pościel\",\"due\":null,\"recurrence\":{\"kind\":\"AFTER_DONE\"}}";

        api.putJson("/tasks/" + UUID.randomUUID(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.interval"));
    }

    @Test
    void refusesAnUnreadableRequest() throws Exception {
        api.putJson("/tasks/" + UUID.randomUUID(), "{\"title\":")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.request"));
    }

    @Test
    void proposesTheNextDateOfARecurringTask() throws Exception {
        String id = api.addTask(api.recurring("Prąd", "2026-12-15", "FIXED", EVERY_TWO_MONTHS));

        api.read("/tasks")
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].recurrence.everyCount").value(2))
                .andExpect(jsonPath("$[0].recurrence.everyUnit").value("MONTH"))
                .andExpect(jsonPath("$[0].scheduledOn").value("2026-12-15"))
                .andExpect(jsonPath("$[0].nextDateIfDoneToday").value("2027-02-15"));
    }

    @Test
    void comesBackTwelveHoursLater() throws Exception {
        String json = "{\"title\":\"Leki\",\"due\":{\"date\":\"2026-12-18\",\"time\":\"20:00\"},"
                + "\"recurrence\":{\"kind\":\"FIXED\",\"everyCount\":12,\"everyUnit\":\"HOUR\"}}";
        String id = api.addTask(json);

        api.complete(id, api.completion("2026-12-18", "SCHEDULE")).andExpect(status().isCreated());

        api.read("/tasks")
                .andExpect(jsonPath("$[0].recurrence.everyUnit").value("HOUR"))
                .andExpect(jsonPath("$[0].due.date").value("2026-12-19"))
                .andExpect(jsonPath("$[0].due.time").value("08:00:00"))
                .andExpect(jsonPath("$[0].nextDateIfDoneToday").value("2026-12-19"))
                .andExpect(jsonPath("$[0].nextTimeIfDoneNow").value("20:00:00"));
    }

    @Test
    void comesBackInTheMorningInsteadOfAtNight() throws Exception {
        String json = "{\"title\":\"Krople do oczu\",\"due\":{\"date\":\"2026-12-18\",\"time\":\"20:00\"},"
                + "\"recurrence\":{\"kind\":\"FIXED\",\"everyCount\":3,\"everyUnit\":\"HOUR\","
                + "\"quietAtNight\":true}}";
        String id = api.addTask(json);

        api.complete(id, api.completion("2026-12-18", "SCHEDULE")).andExpect(status().isCreated());

        api.read("/tasks")
                .andExpect(jsonPath("$[0].recurrence.quietAtNight").value(true))
                .andExpect(jsonPath("$[0].due.date").value("2026-12-19"))
                .andExpect(jsonPath("$[0].due.time").value("08:00:00"))
                .andExpect(jsonPath("$[0].nextTimeIfDoneNow").value("11:00:00"));
    }

    @Test
    void leavesTheNightOutOfTasksWithoutTheSwitch() throws Exception {
        String json = "{\"title\":\"Leki\",\"due\":{\"date\":\"2026-12-18\",\"time\":\"20:00\"},"
                + "\"recurrence\":{\"kind\":\"FIXED\",\"everyCount\":3,\"everyUnit\":\"HOUR\"}}";
        String id = api.addTask(json);

        api.complete(id, api.completion("2026-12-18", "SCHEDULE")).andExpect(status().isCreated());

        api.read("/tasks")
                .andExpect(jsonPath("$[0].recurrence.quietAtNight").value(false))
                .andExpect(jsonPath("$[0].due.time").value("23:00:00"));
    }

    @Test
    void refusesTheNightForTasksNotRepeatedByTheHour() throws Exception {
        String every = "\"everyCount\":1,\"everyUnit\":\"DAY\",\"quietAtNight\":true";

        api.putJson("/tasks/" + UUID.randomUUID(), api.recurring("Kwiaty", "2026-12-18", "FIXED", every))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.quietAtNight"));
    }

    @Test
    void refusesHoursForADayWithoutAnHour() throws Exception {
        String every = "\"everyCount\":12,\"everyUnit\":\"HOUR\"";

        api.putJson("/tasks/" + UUID.randomUUID(), api.recurring("Leki", "2026-12-18", "AFTER_DONE", every))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.recurrenceHourOfTask"));
    }

    @Test
    void refusesToRemindHoursEarlierAsALead() throws Exception {
        String due = "{\"date\":\"2026-12-18\",\"time\":\"16:00\"}";
        String reminder = "{\"beforeCount\":2,\"beforeUnit\":\"HOUR\"}";

        api.putJson("/tasks/" + UUID.randomUUID(), api.reminded(due, reminder))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.reminder"));
    }

    @Test
    void movesOnlyThisOnce() throws Exception {
        String id = api.addTask(api.recurring("Prąd", "2026-12-15", "FIXED", EVERY_TWO_MONTHS));

        api.putJson("/tasks/" + id + "/due", "{\"date\":\"2026-12-19\",\"time\":\"09:00\",\"scope\":\"ONCE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.due.date").value("2026-12-19"))
                .andExpect(jsonPath("$.due.time").value("09:00:00"))
                .andExpect(jsonPath("$.scheduledOn").value("2026-12-15"));
    }

    @Test
    void movesTheWholeSchedule() throws Exception {
        String id = api.addTask(api.recurring("Prąd", "2026-12-15", "FIXED", EVERY_TWO_MONTHS));

        api.putJson("/tasks/" + id + "/due", "{\"date\":\"2026-12-20\",\"scope\":\"SCHEDULE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.due.date").value("2026-12-20"))
                .andExpect(jsonPath("$.scheduledOn").value("2026-12-20"));
    }

    @Test
    void refusesToMoveWithoutADate() throws Exception {
        String id = api.addTask(api.oneOff("Kran", null));

        api.putJson("/tasks/" + id + "/due", "{\"scope\":\"ONCE\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.due"));
    }

    @Test
    void finishesAOneOffTaskAndKeepsItInTheHistory() throws Exception {
        String id = api.addTask(api.oneOff("Oddać książkę", "2026-12-16"));
        String completionId = UUID.randomUUID().toString();

        api.putJson("/tasks/" + id + "/completions/" + completionId, api.completion("2026-12-17", "SCHEDULE"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.finished").value(true));

        api.read("/completions")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(completionId))
                .andExpect(jsonPath("$[0].taskId").value(id))
                .andExpect(jsonPath("$[0].doneOn").value("2026-12-17"))
                .andExpect(jsonPath("$[0].due.date").value("2026-12-16"));
    }

    @Test
    void changesNothingWhenTheSameCompletionArrivesTwice() throws Exception {
        String id = api.addTask(api.recurring("Pościel", "2026-12-12", "AFTER_DONE", EVERY_TEN_DAYS));
        String path = "/tasks/" + id + "/completions/" + UUID.randomUUID();

        api.putJson(path, api.completion("2026-12-12", "SCHEDULE")).andExpect(status().isCreated());
        api.putJson(path, api.completion("2026-12-12", "SCHEDULE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.due.date").value("2026-12-22"));
        api.read("/completions").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusesToFinishAFinishedTask() throws Exception {
        String id = api.addTask(api.oneOff("Kurtka", "2026-11-12"));
        api.complete(id, api.completion("2026-12-17", "SCHEDULE")).andExpect(status().isCreated());

        api.complete(id, api.completion("2026-12-17", "SCHEDULE"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.task.finished"));
    }

    @Test
    void setsTheChosenNextDate() throws Exception {
        String id = api.addTask(api.recurring("Filtr", "2026-12-17", "AFTER_DONE", EVERY_TEN_DAYS));
        String json = "{\"doneOn\":\"2026-12-17\",\"next\":\"CHOSEN\",\"nextDue\":{\"date\":\"2027-01-10\"}}";

        api.complete(id, json)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.due.date").value("2027-01-10"));
    }

    @Test
    void leavesARecurringTaskWithoutADate() throws Exception {
        String id = api.addTask(api.recurring("Filtr", "2026-12-17", "AFTER_DONE", EVERY_TEN_DAYS));

        api.complete(id, api.completion("2026-12-17", "UNDATED"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.due").isEmpty())
                .andExpect(jsonPath("$.finished").value(false));
    }

    @Test
    void undoesTheNewestCompletion() throws Exception {
        String id = api.addTask(api.recurring("Prąd", "2026-12-15", "FIXED", EVERY_TWO_MONTHS));
        String completionId = UUID.randomUUID().toString();
        api.putJson("/tasks/" + id + "/completions/" + completionId, api.completion("2026-12-17", "SCHEDULE"));

        api.remove("/tasks/" + id + "/completions/" + completionId).andExpect(status().isNoContent());

        api.read("/completions").andExpect(jsonPath("$", hasSize(0)));
        api.read("/tasks")
                .andExpect(jsonPath("$[0].due.date").value("2026-12-15"))
                .andExpect(jsonPath("$[0].scheduledOn").value("2026-12-15"));
    }

    @Test
    void refusesToUndoACompletionThatIsNotTheNewest() throws Exception {
        String id = api.addTask(api.recurring("Pościel", "2026-12-12", "AFTER_DONE", EVERY_TEN_DAYS));
        String first = UUID.randomUUID().toString();
        api.putJson("/tasks/" + id + "/completions/" + first, api.completion("2026-12-12", "SCHEDULE"));
        api.complete(id, api.completion("2026-12-22", "SCHEDULE"));

        api.remove("/tasks/" + id + "/completions/" + first)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.completion.notNewest"));
    }

    @Test
    void movesTheTaskWithItsHistoryToTheTrashAndBack() throws Exception {
        String id = api.addTask(api.oneOff("Kurtka", "2026-11-12"));
        api.complete(id, api.completion("2026-12-17", "SCHEDULE"));

        api.trash(id).andExpect(status().isNoContent());
        api.trash(id).andExpect(status().isNoContent());

        api.read("/tasks").andExpect(jsonPath("$", hasSize(0)));
        api.read("/completions").andExpect(jsonPath("$", hasSize(0)));
        api.read("/trash")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].title").value("Kurtka"))
                .andExpect(jsonPath("$[0].purgedOn").isNotEmpty());

        api.remove("/trash/" + id).andExpect(status().isNoContent());

        api.read("/trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/tasks").andExpect(jsonPath("$[0].finished").value(true));
        api.read("/completions").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void emptiesTheTrashWithoutTouchingOtherTasks() throws Exception {
        String trashed = api.addTask(api.oneOff("Kurtka", "2026-11-12"));
        api.addTask(api.oneOff("Kran", null));
        api.trash(trashed);

        api.remove("/trash").andExpect(status().isNoContent());

        api.read("/trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/tasks").andExpect(jsonPath("$", hasSize(1)));
        api.remove("/trash/" + trashed).andExpect(status().isNotFound());
    }

    @Test
    void doesNotChangeATaskInTheTrash() throws Exception {
        String id = api.addTask(api.oneOff("Kurtka", "2026-11-12"));
        api.trash(id);

        api.complete(id, api.completion("2026-12-17", "SCHEDULE"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.task.inTrash"));
        api.putJson("/tasks/" + id, api.oneOff("Kurtka zimowa", null)).andExpect(status().isUnprocessableContent());
    }

    @Test
    void saysAnUnknownTaskDoesNotExist() throws Exception {
        String path = "/tasks/" + UUID.randomUUID();

        api.putJson(path + "/due", "{\"date\":\"2026-12-20\",\"scope\":\"ONCE\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.task.notFound"));
        api.complete(UUID.randomUUID().toString(), api.completion("2026-12-17", "SCHEDULE"))
                .andExpect(status().isNotFound());
    }

    @Test
    void remindsSomeHoursBeforeAndThenEveryHour() throws Exception {
        String reminder = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"beforeMinutes\":180,\"repeatEveryMinutes\":60}";

        String id = api.addTask(api.reminded("{\"date\":\"2026-12-18\",\"time\":\"16:00\"}", reminder));

        api.read("/tasks")
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].reminder.beforeCount").value(0))
                .andExpect(jsonPath("$[0].reminder.beforeUnit").value("DAY"))
                .andExpect(jsonPath("$[0].reminder.beforeMinutes").value(180))
                .andExpect(jsonPath("$[0].reminder.repeatEveryDays").isEmpty())
                .andExpect(jsonPath("$[0].reminder.repeatEveryMinutes").value(60));
    }

    @Test
    void marksAReminderImportantAndKeepsOthersOrdinary() throws Exception {
        String due = "{\"date\":\"2026-12-18\",\"time\":\"09:00\"}";
        String important = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"important\":true}";
        String ordinary = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\"}";
        String pills = api.addTask(api.reminded(due, important));

        api.read("/tasks").andExpect(jsonPath("$[0].reminder.important").value(true));

        api.putJson("/tasks/" + pills, api.reminded(due, ordinary))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminder.important").value(false));
    }

    @Test
    void goesBackFromHoursToDays() throws Exception {
        String due = "{\"date\":\"2026-12-18\",\"time\":\"16:00\"}";
        String hours = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"beforeMinutes\":180,\"repeatEveryMinutes\":60}";
        String days = "{\"beforeCount\":2,\"beforeUnit\":\"DAY\",\"repeatEveryDays\":1}";
        String id = api.addTask(api.reminded(due, hours));

        api.putJson("/tasks/" + id, api.reminded(due, days))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminder.beforeCount").value(2))
                .andExpect(jsonPath("$.reminder.beforeMinutes").isEmpty())
                .andExpect(jsonPath("$.reminder.repeatEveryDays").value(1))
                .andExpect(jsonPath("$.reminder.repeatEveryMinutes").isEmpty());
    }

    @Test
    void refusesToCountHoursBeforeATaskWithoutAnHour() throws Exception {
        String reminder = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"beforeMinutes\":180}";

        api.putJson("/tasks/" + UUID.randomUUID(), api.reminded("{\"date\":\"2026-12-18\"}", reminder))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.reminderHourOfTask"));
    }

    @Test
    void refusesRemindersMoreOftenThanEveryFiveMinutes() throws Exception {
        String reminder = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"repeatEveryMinutes\":4}";

        api.putJson("/tasks/" + UUID.randomUUID(), api.reminded("{\"date\":\"2026-12-18\"}", reminder))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.reminder"));
    }
}
