package com.sladamos.organizer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.core.phone.infrastructure.PhoneMigrations;
import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.TaskSchedule;
import com.sladamos.organizer.infrastructure.migration.OrganizerMigrations;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class PhoneOrganizerPostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final String OWNER = "homeapp";
    private static final String OWNER_PASSWORD = "homeapp-test";
    private static final String PHONE_ID = "6b0f5f0e-2a53-4f0c-9a55-2f1f5d0c7a11";
    private static final String PHONE_KEY = "phone-key";
    private static final String WRONG_KEY = "wrong-key";
    private static final String WRITTEN_AT = "2026-12-18T09:30";
    private static final String NO_DATE = "NULL, NULL";
    private static final String ONE_OFF = "'NONE', NULL, NULL, NULL, NULL";
    private static final String PLACE =
            "coalesce(due_date::text, '-') || ' ' || coalesce(to_char(due_time, 'HH24:MI'), '-')"
                    + " || ' ' || coalesce(scheduled_on::text, '-') || ' ' || coalesce(fixed_day::text, '-')"
                    + " || ' ' || finished";

    private final LocalDate today = LocalDate.now(ZoneOffset.UTC);
    private final String taskId = UUID.randomUUID().toString();
    private final String completionId = UUID.randomUUID().toString();
    private final String monthlyFromToday = "'FIXED', 1, 'MONTH', '" + today + "', " + today.getDayOfMonth();

    @BeforeAll
    static void prepareSupabaseLikeDatabase() throws SQLException {
        executeAsSuperuser(
                "CREATE ROLE anon NOLOGIN",
                "CREATE ROLE authenticated NOLOGIN",
                "CREATE ROLE " + OWNER + " LOGIN PASSWORD '" + OWNER_PASSWORD + "'",
                "GRANT ALL ON SCHEMA public TO " + OWNER,
                "GRANT CREATE ON DATABASE " + POSTGRES.getDatabaseName() + " TO " + OWNER,
                "GRANT USAGE ON SCHEMA public TO anon, authenticated",
                "ALTER DEFAULT PRIVILEGES FOR ROLE " + OWNER
                        + " IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO anon, authenticated");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), OWNER, OWNER_PASSWORD);
        PhoneMigrations phoneMigrations = new PhoneMigrations(dataSource);
        phoneMigrations.migrate();
        OrganizerMigrations organizerMigrations = new OrganizerMigrations(dataSource);
        organizerMigrations.afterPropertiesSet();
    }

    @BeforeEach
    void connectOnePhone() throws SQLException {
        executeAsSuperuser(
                "DELETE FROM organizer.phone_task",
                "DELETE FROM organizer.task",
                "DELETE FROM home_app.phone",
                "INSERT INTO home_app.phone (id, name, key_hash, last_seen_at) VALUES ('" + PHONE_ID
                        + "', 'Pixel 8', encode(sha256('" + PHONE_KEY + "'), 'hex'), now())");
    }

    private static void executeAsSuperuser(String... statements) throws SQLException {
        try (Connection connection = superuserConnection();
                Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private static Connection superuserConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private String answerTo(String role, String sql, String... values) throws SQLException {
        try (Connection connection = superuserConnection();
                Statement roleStatement = connection.createStatement()) {
            roleStatement.execute("SET ROLE " + role);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (int index = 0; index < values.length; index++) {
                    statement.setString(index + 1, values[index]);
                }
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        }
    }

    private String newId() {
        return UUID.randomUUID().toString();
    }

    private String textOf(LocalDate day) {
        return day == null ? null : day.toString();
    }

    private String dueOn(LocalDate day) {
        return "'" + day + "', NULL";
    }

    private String dueAtSix(LocalDate day) {
        return "'" + day + "', '18:00'";
    }

    private void keepTask(String title, String due, String recurrence) throws SQLException {
        keepTaskAs(taskId, "'" + title + "', '', " + due + ", " + recurrence);
    }

    private void keepAnotherTask(String title, String due) throws SQLException {
        keepTaskAs(newId(), "'" + title + "', '', " + due + ", " + ONE_OFF);
    }

    private void keepTaskAs(String id, String values) throws SQLException {
        executeAsSuperuser("INSERT INTO organizer.task (id, title, description, due_date, due_time, recurrence,"
                + " every_count, every_unit, scheduled_on, fixed_day, finished)"
                + " VALUES ('" + id + "', " + values + ", FALSE)");
    }

    private String place() throws SQLException {
        return answerTo(OWNER, "SELECT " + PLACE + " FROM organizer.task WHERE id = ?::uuid", taskId);
    }

    private String writeWith(String phoneKey, String text, String writtenAt) throws SQLException {
        String call = "SELECT put_phone_task(?::uuid, ?, ?::uuid, ?, ?::timestamp)";
        return answerTo("anon", call, PHONE_ID, phoneKey, taskId, text, writtenAt);
    }

    private String write(String text) throws SQLException {
        return writeWith(PHONE_KEY, text, WRITTEN_AT);
    }

    private String completeAs(String usedCompletionId, LocalDate seenDate, String next, LocalDate nextDate)
            throws SQLException {
        return answerTo(
                "anon",
                "SELECT complete_phone_task(?::uuid, ?, ?::uuid, ?::uuid, ?::date, ?::date, ?, ?::date)",
                PHONE_ID,
                PHONE_KEY,
                usedCompletionId,
                taskId,
                textOf(seenDate),
                today.toString(),
                next,
                textOf(nextDate));
    }

    private String complete(LocalDate seenDate) throws SQLException {
        return completeAs(completionId, seenDate, "SCHEDULE", null);
    }

    private String completeAgain(LocalDate seenDate) throws SQLException {
        return completeAs(newId(), seenDate, "SCHEDULE", null);
    }

    private String undo() throws SQLException {
        String call = "SELECT undo_phone_completion(?::uuid, ?, ?::uuid)";
        return answerTo("anon", call, PHONE_ID, PHONE_KEY, completionId);
    }

    private String move(LocalDate seenDate, LocalDate newDate, boolean wholeSchedule) throws SQLException {
        return answerTo(
                "anon",
                "SELECT move_phone_task(?::uuid, ?, ?::uuid, ?::date, ?::date, ?::boolean)",
                PHONE_ID,
                PHONE_KEY,
                taskId,
                textOf(seenDate),
                textOf(newDate),
                Boolean.toString(wholeSchedule));
    }

    private String undoMove(LocalDate seenDate, LocalDate oldDate, LocalDate oldScheduledOn) throws SQLException {
        return answerTo(
                "anon",
                "SELECT undo_phone_move(?::uuid, ?, ?::uuid, ?::date, ?::date, ?::date, ?::integer)",
                PHONE_ID,
                PHONE_KEY,
                taskId,
                textOf(seenDate),
                textOf(oldDate),
                textOf(oldScheduledOn),
                oldScheduledOn == null ? null : Integer.toString(oldScheduledOn.getDayOfMonth()));
    }

    private String agendaWith(String phoneKey, String path) throws SQLException {
        String call = "SELECT jsonb_path_query_array(organizer_agenda(?::uuid, ?, ?::date), '" + path + "')::text";
        return answerTo("anon", call, PHONE_ID, phoneKey, today.toString());
    }

    private String agenda(String path) throws SQLException {
        return agendaWith(PHONE_KEY, path);
    }

    @Test
    void keepsTheSentenceWrittenOnAConnectedPhoneOnce() throws SQLException {
        assertThat(write("  jutro 18\nodebrać paczkę ")).isEqualTo("added");
        assertThat(write("jutro 18 odebrać paczkę")).isEqualTo("added");

        String stored = "SELECT string_agg(written_text || '|' || written_at, ',') FROM organizer.phone_task";
        assertThat(answerTo(OWNER, stored)).isEqualTo("jutro 18 odebrać paczkę|2026-12-18 09:30:00");
        assertThat(agenda("$.waiting[*].text")).isEqualTo("[\"jutro 18 odebrać paczkę\"]");
        assertThat(agenda("$.waiting[*].id")).isEqualTo("[\"" + taskId + "\"]");
    }

    @Test
    void doesNotKeepASentenceThatIsAlreadyATask() throws SQLException {
        keepTask("Paczka", dueOn(today), ONE_OFF);

        assertThat(write("odebrać paczkę")).isEqualTo("added");

        assertThat(agenda("$.waiting[*]")).isEqualTo("[]");
    }

    @Test
    void refusesASentenceThatCannotBeKept() throws SQLException {
        assertThat(write(" \n ")).isEqualTo("wrong_task");
        assertThat(write(null)).isEqualTo("wrong_task");
        assertThat(write("p".repeat(301))).isEqualTo("wrong_task");
        assertThat(writeWith(PHONE_KEY, "paczka", null)).isEqualTo("wrong_task");

        assertThat(write("p".repeat(300))).isEqualTo("added");
    }

    @Test
    void keepsNoMoreThanThreeHundredWaitingSentences() throws SQLException {
        executeAsSuperuser("INSERT INTO organizer.phone_task (id, written_text, written_at)"
                + " SELECT gen_random_uuid(), 'paczka', now()::timestamp FROM generate_series(1, 300)");

        assertThat(write("paczka")).isEqualTo("too_many");
    }

    @Test
    void refusesAPhoneThatIsNotConnected() throws SQLException {
        keepTask("Paczka", dueOn(today), ONE_OFF);

        assertThat(writeWith(WRONG_KEY, "paczka", WRITTEN_AT)).isEqualTo("disconnected");
        assertThat(agendaWith(WRONG_KEY, "$")).isEqualTo("[{\"status\": \"disconnected\"}]");
        assertThat(agendaWith(null, "$")).isEqualTo("[{\"status\": \"disconnected\"}]");
        executeAsSuperuser("DELETE FROM home_app.phone");
        assertThat(complete(today)).isEqualTo("disconnected");
        assertThat(undo()).isEqualTo("disconnected");
        assertThat(move(today, today.plusDays(1), false)).isEqualTo("disconnected");
        assertThat(undoMove(today, today.plusDays(1), null)).isEqualTo("disconnected");
        assertThat(place()).isEqualTo(today + " - - - false");
    }

    @Test
    void showsOverdueNearAndUndatedTasksWithTheUsualHour() throws SQLException {
        keepAnotherTask("Zaległe", dueOn(today.minusDays(400)));
        keepAnotherTask("Za 60 dni", dueOn(today.plusDays(60)));
        keepAnotherTask("Za 61 dni", dueOn(today.plusDays(61)));
        keepAnotherTask("Bez daty", NO_DATE);
        keepAnotherTask("W koszu", dueOn(today));
        keepAnotherTask("Zrobione", dueOn(today));
        executeAsSuperuser(
                "UPDATE organizer.task SET trashed_on = current_date WHERE title = 'W koszu'",
                "UPDATE organizer.task SET finished = TRUE WHERE title = 'Zrobione'");

        assertThat(agenda("$.tasks[*].title")).isEqualTo("[\"Zaległe\", \"Za 60 dni\", \"Bez daty\"]");
        assertThat(agenda("$.reminderHour")).isEqualTo("[\"08:00\"]");
        assertThat(agenda("$.status")).isEqualTo("[\"connected\"]");
    }

    @Test
    void showsAFarTaskOnceItsReminderIsNear() throws SQLException {
        keepTask("Paszport", dueOn(today.plusMonths(6)), ONE_OFF);
        executeAsSuperuser("UPDATE organizer.task SET remind_before_count = 7, remind_before_unit = 'MONTH'");

        assertThat(agenda("$.tasks[*].title")).isEqualTo("[\"Paszport\"]");
        assertThat(agenda("$.tasks[*].reminder.count")).isEqualTo("[7]");
        assertThat(agenda("$.tasks[*].reminder.unit")).isEqualTo("[\"MONTH\"]");
        assertThat(agenda("$.tasks[*].reminder.repeatEveryDays")).isEqualTo("[null]");

        executeAsSuperuser("UPDATE organizer.task SET remind_before_count = 3");
        assertThat(agenda("$.tasks[*].title")).isEqualTo("[]");
    }

    @Test
    void finishesAOneOffTaskAndBringsItBack() throws SQLException {
        keepTask("Paczka", dueAtSix(today), ONE_OFF);

        assertThat(complete(today)).isEqualTo("done");
        assertThat(complete(today)).isEqualTo("done");

        assertThat(place()).isEqualTo(today + " 18:00 - - true");
        assertThat(agenda("$.tasks[*]")).isEqualTo("[]");
        assertThat(agenda("$.doneToday[*].title")).isEqualTo("[\"Paczka\"]");
        assertThat(agenda("$.doneToday[*].completionId")).isEqualTo("[\"" + completionId + "\"]");
        assertThat(completeAgain(today)).isEqualTo("changed");

        assertThat(undo()).isEqualTo("undone");
        assertThat(undo()).isEqualTo("undone");
        assertThat(place()).isEqualTo(today + " 18:00 - - false");
        assertThat(agenda("$.doneToday[*]")).isEqualTo("[]");
    }

    @Test
    void movesARecurringTaskToItsNextDateOnlyOnce() throws SQLException {
        LocalDate next = today.plusMonths(1);
        keepTask("Czynsz", dueAtSix(today), monthlyFromToday);
        assertThat(agenda("$.tasks[*].nextDate")).isEqualTo("[\"" + next + "\"]");

        assertThat(complete(today)).isEqualTo("done");
        assertThat(complete(today)).isEqualTo("done");

        assertThat(place()).isEqualTo(next + " 18:00 " + next + " " + today.getDayOfMonth() + " false");
        assertThat(agenda("$.tasks[*].lastDoneOn")).isEqualTo("[\"" + today + "\"]");
        assertThat(completeAgain(today)).isEqualTo("changed");

        assertThat(undo()).isEqualTo("undone");
        assertThat(place()).isEqualTo(today + " 18:00 " + today + " " + today.getDayOfMonth() + " false");
    }

    @Test
    void countsFromTheDayOfDoingWhenTheTaskRepeatsAfterDone() throws SQLException {
        LocalDate late = today.minusDays(4);
        keepTask("Kwiaty", dueOn(late), "'AFTER_DONE', 10, 'DAY', NULL, NULL");

        assertThat(complete(late)).isEqualTo("done");

        assertThat(place()).isEqualTo(today.plusDays(10) + " - - - false");
    }

    @Test
    void takesTheDateChosenForTheNextTime() throws SQLException {
        LocalDate chosen = today.plusDays(20);
        keepTask("Czynsz", dueOn(today), monthlyFromToday);

        assertThat(completeAs(completionId, today, "CHOSEN", null)).isEqualTo("wrong_task");
        assertThat(completeAs(completionId, today, "CHOSEN", chosen)).isEqualTo("done");

        LocalDate next = today.plusMonths(1);
        assertThat(place()).isEqualTo(chosen + " - " + next + " " + today.getDayOfMonth() + " false");
    }

    @Test
    void leavesTheTaskWithoutADateAndStartsTheScheduleAgainOnceItIsKnown() throws SQLException {
        LocalDate known = today.plusDays(3);
        keepTask("Czynsz", dueOn(today), monthlyFromToday);

        assertThat(completeAs(completionId, today, "UNDATED", null)).isEqualTo("done");
        assertThat(place()).isEqualTo("- - - - false");

        assertThat(move(null, known, false)).isEqualTo("moved");
        assertThat(place()).isEqualTo(known + " - " + known + " " + known.getDayOfMonth() + " false");
    }

    @Test
    void movesOneTimeOrTheWholeSchedule() throws SQLException {
        LocalDate tomorrow = today.plusDays(1);
        LocalDate later = today.plusDays(2);
        keepTask("Czynsz", dueAtSix(today), monthlyFromToday);

        assertThat(move(today, tomorrow, false)).isEqualTo("moved");
        assertThat(move(today, tomorrow, false)).isEqualTo("moved");
        assertThat(place()).isEqualTo(tomorrow + " 18:00 " + today + " " + today.getDayOfMonth() + " false");

        assertThat(move(today, later, true)).isEqualTo("changed");
        assertThat(move(tomorrow, later, true)).isEqualTo("moved");
        assertThat(place()).isEqualTo(later + " 18:00 " + later + " " + later.getDayOfMonth() + " false");
    }

    @Test
    void bringsAMovedTaskBackWithItsWholeSchedule() throws SQLException {
        LocalDate later = today.plusDays(2);
        keepTask("Czynsz", dueAtSix(today), monthlyFromToday);
        String before = place();
        assertThat(agenda("$.tasks[*].scheduledOn")).isEqualTo("[\"" + today + "\"]");
        assertThat(agenda("$.tasks[*].scheduledDayOfMonth")).isEqualTo("[" + today.getDayOfMonth() + "]");
        assertThat(move(today, later, true)).isEqualTo("moved");

        assertThat(undoMove(later, today, null)).isEqualTo("changed");
        assertThat(undoMove(later, null, today)).isEqualTo("wrong_task");
        assertThat(undoMove(later, today, today)).isEqualTo("moved");
        assertThat(undoMove(later, today, today)).isEqualTo("moved");

        assertThat(place()).isEqualTo(before);
        assertThat(undoMove(later.plusDays(1), later, later)).isEqualTo("changed");
    }

    @Test
    void takesAwayADateThatTheTaskDidNotHave() throws SQLException {
        LocalDate tomorrow = today.plusDays(1);
        keepTask("Kran", NO_DATE, ONE_OFF);
        assertThat(move(null, tomorrow, false)).isEqualTo("moved");

        assertThat(undoMove(tomorrow, null, null)).isEqualTo("moved");

        assertThat(place()).isEqualTo("- - - - false");
    }

    @Test
    void doesNotTouchATaskThatIsGone() throws SQLException {
        LocalDate tomorrow = today.plusDays(1);
        assertThat(complete(today)).isEqualTo("changed");
        assertThat(move(today, tomorrow, false)).isEqualTo("changed");

        keepTask("Paczka", dueOn(today), ONE_OFF);
        executeAsSuperuser("UPDATE organizer.task SET trashed_on = current_date");
        assertThat(complete(today)).isEqualTo("changed");
        assertThat(move(today, tomorrow, false)).isEqualTo("changed");
    }

    @Test
    void undoesOnlyTheNewestCompletion() throws SQLException {
        keepTask("Czynsz", dueOn(today), monthlyFromToday);
        assertThat(complete(today)).isEqualTo("done");
        assertThat(completeAgain(today.plusMonths(1))).isEqualTo("done");

        assertThat(undo()).isEqualTo("changed");
    }

    @Test
    void refusesValuesThatMakeNoSense() throws SQLException {
        keepTask("Paczka", dueOn(today), ONE_OFF);

        assertThat(move(today, null, false)).isEqualTo("wrong_task");
        assertThat(move(today, LocalDate.of(1999, 12, 31), false)).isEqualTo("wrong_task");
        assertThat(move(today, LocalDate.of(2200, 1, 1), false)).isEqualTo("wrong_task");
        assertThat(completeAs(completionId, today, "LATER", null)).isEqualTo("wrong_task");
        assertThat(completeAs(completionId, today, null, null)).isEqualTo("wrong_task");
        assertThat(completeAs(null, today, "SCHEDULE", null)).isEqualTo("wrong_task");
    }

    @ParameterizedTest
    @CsvSource({
        "2026-01-31, 31, 1, MONTH, 2026-01-31",
        "2026-02-28, 31, 1, MONTH, 2026-02-28",
        "2026-01-31, 31, 1, MONTH, 2026-05-31",
        "2024-02-29, 29, 1, YEAR, 2024-02-29",
        "2027-02-28, 29, 1, YEAR, 2027-02-28",
        "2026-12-18, 18, 2, WEEK, 2026-12-18",
        "2026-12-18, 18, 2, WEEK, 2027-01-01",
        "2026-12-18, 18, 3, DAY, 2026-12-30",
        "2026-08-31, 31, 6, MONTH, 2026-08-01"
    })
    void countsTheNextDateExactlyLikeTheComputer(
            LocalDate scheduledOn, int dayOfMonth, int count, PeriodUnit unit, LocalDate after) throws SQLException {
        TaskSchedule schedule = new TaskSchedule(scheduledOn, dayOfMonth);
        Interval interval = new Interval(count, unit);
        TaskSchedule next = schedule.firstAfter(after, interval);

        String counted = answerTo(
                OWNER,
                "SELECT organizer.next_scheduled_day(?::date, ?::integer, ?::integer, ?, ?::date)",
                scheduledOn.toString(),
                Integer.toString(dayOfMonth),
                Integer.toString(count),
                unit.name(),
                after.toString());

        assertThat(counted).isEqualTo(next.scheduledOn().toString());
    }

    @Test
    void letsOnlyThePublicKeyOfThePhoneCallTheFunctionsAndNobodyReadTheTables() {
        List<String> phoneCalls = List.of(
                "organizer_agenda(NULL::uuid, NULL, NULL::date)",
                "put_phone_task(NULL::uuid, NULL, NULL::uuid, NULL, NULL::timestamp)",
                "complete_phone_task(NULL::uuid, NULL, NULL::uuid, NULL::uuid, NULL::date, NULL::date, NULL, NULL::date)",
                "undo_phone_completion(NULL::uuid, NULL, NULL::uuid)",
                "move_phone_task(NULL::uuid, NULL, NULL::uuid, NULL::date, NULL::date, NULL::boolean)",
                "undo_phone_move(NULL::uuid, NULL, NULL::uuid, NULL::date, NULL::date, NULL::date, NULL::integer)");
        List<String> hiddenFromPhones = List.of(
                "count(*) FROM organizer.task",
                "count(*) FROM organizer.phone_task",
                "organizer.next_scheduled_day('2026-12-18'::date, 18, 1, 'DAY', '2026-12-18'::date)");

        assertThat(phoneCalls).allSatisfy(call -> assertThatThrownBy(() -> answerTo("authenticated", "SELECT " + call))
                .hasMessageContaining("permission denied"));
        assertThat(hiddenFromPhones).allSatisfy(query -> assertThatThrownBy(() -> answerTo("anon", "SELECT " + query))
                .hasMessageContaining("permission denied"));
    }
}
