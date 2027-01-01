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
                "DELETE FROM organizer.sticky_note",
                "DELETE FROM organizer.checklist",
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

    private String plan(String text, String plan) throws SQLException {
        return planAs(taskId, text, plan);
    }

    private String planAs(String id, String text, String plan) throws SQLException {
        String call = "SELECT plan_phone_task(?::uuid, ?, ?::uuid, ?, ?, ?::timestamp, ?)";
        return answerTo("anon", call, PHONE_ID, PHONE_KEY, id, text, "", WRITTEN_AT, plan);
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

    private String rescheduleWith(String phoneKey, String seen, String changed) throws SQLException {
        return answerTo(
                "anon",
                "SELECT reschedule_phone_task(?::uuid, ?, ?::uuid, " + seen + ", " + changed + ", false)",
                PHONE_ID,
                phoneKey,
                taskId);
    }

    private String reschedule(String seen, String changed) throws SQLException {
        return rescheduleWith(PHONE_KEY, seen, changed);
    }

    private String undoReschedule(String seen, String old, String oldSchedule) throws SQLException {
        return answerTo(
                "anon",
                "SELECT undo_phone_reschedule(?::uuid, ?, ?::uuid, " + seen + ", " + old + ", " + oldSchedule + ")",
                PHONE_ID,
                PHONE_KEY,
                taskId);
    }

    private String describeWith(String phoneKey, String seen, String description) throws SQLException {
        String call = "SELECT describe_phone_task(?::uuid, ?, ?::uuid, ?, ?)";
        return answerTo("anon", call, PHONE_ID, phoneKey, taskId, seen, description);
    }

    private String describe(String seen, String description) throws SQLException {
        return describeWith(PHONE_KEY, seen, description);
    }

    private String writeDescribed(String text, String description) throws SQLException {
        String call = "SELECT write_phone_task(?::uuid, ?, ?::uuid, ?, ?, ?::timestamp)";
        return answerTo("anon", call, PHONE_ID, PHONE_KEY, taskId, text, description, WRITTEN_AT);
    }

    private String agendaWith(String phoneKey, String path) throws SQLException {
        String call = "SELECT jsonb_path_query_array(organizer_agenda(?::uuid, ?, ?::date), '" + path + "')::text";
        return answerTo("anon", call, PHONE_ID, phoneKey, today.toString());
    }

    private String agenda(String path) throws SQLException {
        return agendaWith(PHONE_KEY, path);
    }

    private String saveNoteWith(String phoneKey, String noteId, String text, String colour, String seenText)
            throws SQLException {
        return answerTo(
                "anon",
                "SELECT put_phone_sticky_note(?::uuid, ?, ?::uuid, ?, ?, ?, ?::date)",
                PHONE_ID,
                phoneKey,
                noteId,
                text,
                colour,
                seenText,
                today.toString());
    }

    private String addNote(String noteId, String text) throws SQLException {
        return saveNoteWith(PHONE_KEY, noteId, text, "YELLOW", null);
    }

    private String editNote(String noteId, String text, String seenText) throws SQLException {
        return saveNoteWith(PHONE_KEY, noteId, text, "BLUE", seenText);
    }

    private String settleNote(String noteId) throws SQLException {
        String call = "SELECT settle_phone_sticky_note(?::uuid, ?, ?::uuid, ?::date)";
        return answerTo("anon", call, PHONE_ID, PHONE_KEY, noteId, today.toString());
    }

    private String restoreNote(String noteId) throws SQLException {
        String call = "SELECT restore_phone_sticky_note(?::uuid, ?, ?::uuid)";
        return answerTo("anon", call, PHONE_ID, PHONE_KEY, noteId);
    }

    private String notesWith(String phoneKey, String path) throws SQLException {
        String call = "SELECT jsonb_path_query_array(organizer_sticky_notes(?::uuid, ?), '" + path + "')::text";
        return answerTo("anon", call, PHONE_ID, phoneKey);
    }

    private String notes() throws SQLException {
        return notesWith(PHONE_KEY, "$.notes[*].text");
    }

    @Test
    void addsAStickyNoteFromThePhoneOnceInFrontOfTheOthers() throws SQLException {
        String first = newId();
        String second = newId();

        assertThat(addNote(first, "  Filmy:\r\n– Diuna 2\n ")).isEqualTo("saved");
        assertThat(addNote(second, "Wiertarka")).isEqualTo("saved");
        assertThat(addNote(first, "Filmy:\n– Diuna 2")).isEqualTo("saved");

        assertThat(notes()).isEqualTo("[\"Wiertarka\", \"Filmy:\\n– Diuna 2\"]");
        assertThat(notesWith(PHONE_KEY, "$.notes[0].colour")).isEqualTo("[\"YELLOW\"]");
        assertThat(notesWith(PHONE_KEY, "$.notes[0].id")).isEqualTo("[\"" + second + "\"]");
    }

    @Test
    void changesAStickyNoteThatLooksAsItDidOnThePhone() throws SQLException {
        String note = newId();
        addNote(note, "Wiertarka");

        assertThat(editNote(note, "Wiertarka Tomka", "Wiertarka")).isEqualTo("saved");
        assertThat(editNote(note, "Wiertarka Tomka", "Wiertarka")).isEqualTo("saved");

        assertThat(notes()).isEqualTo("[\"Wiertarka Tomka\"]");
        assertThat(notesWith(PHONE_KEY, "$.notes[0].colour")).isEqualTo("[\"BLUE\"]");
    }

    @Test
    void keepsBothTextsWhenTheNoteWasChangedOrSettledOnTheComputer() throws SQLException {
        String note = newId();
        addNote(note, "Z komputera");

        assertThat(editNote(note, "Z telefonu", "Widziane")).isEqualTo("saved");
        assertThat(editNote(note, "Z telefonu", "Widziane")).isEqualTo("saved");
        assertThat(notes()).isEqualTo("[\"Z telefonu\", \"Z komputera\"]");

        settleNote(note);
        assertThat(editNote(note, "Po koszu", "Z komputera")).isEqualTo("saved");
        assertThat(notes()).isEqualTo("[\"Po koszu\", \"Z telefonu\"]");
    }

    @Test
    void bringsBackAChangedNoteThatTheComputerRemovedForGood() throws SQLException {
        String note = newId();

        assertThat(editNote(note, "Wiertarka Tomka", "Wiertarka")).isEqualTo("saved");
        assertThat(editNote(note, "Wiertarka Adama", "Wiertarka Tomka")).isEqualTo("saved");

        assertThat(notes()).isEqualTo("[\"Wiertarka Adama\"]");
        assertThat(notesWith(PHONE_KEY, "$.notes[0].id")).isEqualTo("[\"" + note + "\"]");
    }

    @Test
    void settlesAStickyNoteAndBringsItBackToItsPlace() throws SQLException {
        String older = newId();
        addNote(older, "Starsza");
        addNote(newId(), "Nowsza");

        assertThat(settleNote(older)).isEqualTo("settled");
        assertThat(settleNote(older)).isEqualTo("settled");
        assertThat(notes()).isEqualTo("[\"Nowsza\"]");

        assertThat(restoreNote(older)).isEqualTo("restored");
        assertThat(notes()).isEqualTo("[\"Nowsza\", \"Starsza\"]");
    }

    @Test
    void refusesAStickyNoteThatCannotBeKept() throws SQLException {
        assertThat(addNote(newId(), " \n ")).isEqualTo("wrong_note");
        assertThat(addNote(newId(), null)).isEqualTo("wrong_note");
        assertThat(addNote(newId(), "n".repeat(1001))).isEqualTo("wrong_note");
        assertThat(saveNoteWith(PHONE_KEY, newId(), "Kolor", "GOLD", null)).isEqualTo("wrong_note");
        assertThat(addNote(newId(), "n".repeat(1000))).isEqualTo("saved");
        executeAsSuperuser("INSERT INTO organizer.sticky_note (id, note_text, colour, position, added_on)"
                + " SELECT gen_random_uuid(), 'n', 'PINK', i, current_date FROM generate_series(1, 299) i");

        assertThat(addNote(newId(), "Za dużo")).isEqualTo("too_many");
    }

    @Test
    void showsNoStickyNotesToAPhoneThatIsNotConnected() throws SQLException {
        String note = newId();
        addNote(note, "Wiertarka");

        assertThat(notesWith(WRONG_KEY, "$")).isEqualTo("[{\"status\": \"disconnected\"}]");
        assertThat(saveNoteWith(WRONG_KEY, newId(), "Obca", "PINK", null)).isEqualTo("disconnected");
        String settle = "SELECT settle_phone_sticky_note(?::uuid, ?, ?::uuid, current_date)";
        assertThat(answerTo("anon", settle, PHONE_ID, WRONG_KEY, note)).isEqualTo("disconnected");
        String restore = "SELECT restore_phone_sticky_note(?::uuid, ?, ?::uuid)";
        assertThat(answerTo("anon", restore, PHONE_ID, WRONG_KEY, note)).isEqualTo("disconnected");
        assertThat(notes()).isEqualTo("[\"Wiertarka\"]");
    }

    private String keepList(String name, String kind) throws SQLException {
        String id = newId();
        executeAsSuperuser("INSERT INTO organizer.checklist (id, name, kind) VALUES ('" + id + "', '" + name + "', '"
                + kind + "')");
        return id;
    }

    private String changeListWith(String phoneKey, String listId, String items) throws SQLException {
        String call = "SELECT change_phone_checklist(?::uuid, ?, ?::uuid, ?::jsonb)";
        return answerTo("anon", call, PHONE_ID, phoneKey, listId, items);
    }

    private String changeList(String listId, String items) throws SQLException {
        return changeListWith(PHONE_KEY, listId, items);
    }

    private String changeItem(String listId, String itemId, String change) throws SQLException {
        return changeList(listId, "{\"" + itemId + "\":" + change + "}");
    }

    private String archiveList(String listId, boolean archived) throws SQLException {
        String call = "SELECT archive_phone_checklist(?::uuid, ?, ?::uuid, " + archived + ", ?::date)";
        return answerTo("anon", call, PHONE_ID, PHONE_KEY, listId, today.toString());
    }

    private String listsWith(String phoneKey, String path) throws SQLException {
        String call = "SELECT jsonb_path_query_array(organizer_checklists(?::uuid, ?), '" + path + "')::text";
        return answerTo("anon", call, PHONE_ID, phoneKey);
    }

    private String lists(String path) throws SQLException {
        return listsWith(PHONE_KEY, "$.lists[*]" + path);
    }

    @Test
    void ticksAndAddsItemsFromThePhone() throws SQLException {
        String list = keepList("Zakupy", "ONE_TIME");
        String milk = newId();
        String bread = newId();

        assertThat(changeItem(list, milk, "{\"text\":\" Mleko \"}")).isEqualTo("saved");
        assertThat(changeItem(list, milk, "{\"text\":\"Mleko\"}")).isEqualTo("saved");
        assertThat(changeItem(list, bread, "{\"text\":\"Chleb\",\"checked\":true}"))
                .isEqualTo("saved");

        assertThat(lists(".items[*].text")).isEqualTo("[\"Mleko\", \"Chleb\"]");
        assertThat(lists(".items[*].checked")).isEqualTo("[false, true]");
        String both = "{\"" + milk + "\":{\"checked\":true},\"" + bread + "\":{\"checked\":false}}";
        assertThat(changeList(list, both)).isEqualTo("saved");
        assertThat(lists(".items[*].checked")).isEqualTo("[true, false]");
        assertThat(lists(".items[*].text")).isEqualTo("[\"Mleko\", \"Chleb\"]");
    }

    @Test
    void showsThePhoneTheNewestListsFirstAndOnlyOpenOnes() throws SQLException {
        keepList("Starsza", "REUSABLE");
        String archived = keepList("Gotowa", "ONE_TIME");
        String trashed = keepList("W koszu", "ONE_TIME");
        executeAsSuperuser("UPDATE organizer.checklist SET trashed_on = current_date WHERE id = '" + trashed + "'");
        keepList("Nowsza", "ONE_TIME");

        assertThat(archiveList(archived, true)).isEqualTo("saved");
        assertThat(archiveList(archived, true)).isEqualTo("saved");
        assertThat(lists(".name")).isEqualTo("[\"Nowsza\", \"Starsza\"]");
        assertThat(lists(".kind")).isEqualTo("[\"ONE_TIME\", \"REUSABLE\"]");

        assertThat(archiveList(archived, false)).isEqualTo("saved");
        assertThat(lists(".name")).isEqualTo("[\"Nowsza\", \"Gotowa\", \"Starsza\"]");
        assertThat(archiveList(newId(), true)).isEqualTo("missing");
        assertThat(archiveList(trashed, true)).isEqualTo("missing");
    }

    @Test
    void leavesItemsAndListsRemovedOnTheComputerRemoved() throws SQLException {
        String list = keepList("Zakupy", "ONE_TIME");

        assertThat(changeItem(list, newId(), "{\"checked\":true}")).isEqualTo("saved");
        assertThat(lists(".items[*]")).isEqualTo("[]");
        assertThat(changeItem(newId(), newId(), "{\"text\":\"Mleko\"}")).isEqualTo("missing");
        archiveList(list, true);
        assertThat(changeItem(list, newId(), "{\"text\":\"Mleko\"}")).isEqualTo("missing");
    }

    @Test
    void refusesItemsThatCannotBeKept() throws SQLException {
        String list = keepList("Zakupy", "ONE_TIME");

        assertThat(changeItem(list, newId(), "{\"text\":\"  \"}")).isEqualTo("wrong_item");
        assertThat(changeItem(list, newId(), "{\"text\":\"" + "n".repeat(201) + "\"}"))
                .isEqualTo("wrong_item");
        assertThat(changeItem(list, "no-id", "{\"text\":\"Mleko\"}")).isEqualTo("wrong_item");
        assertThat(changeItem(list, newId(), "{\"checked\":\"yes\"}")).isEqualTo("wrong_item");
        assertThat(changeItem(list, newId(), "{\"text\":5}")).isEqualTo("wrong_item");
        assertThat(changeItem(list, newId(), "null")).isEqualTo("wrong_item");
        assertThat(changeList(list, "[]")).isEqualTo("wrong_item");
        assertThat(changeList(list, null)).isEqualTo("wrong_item");
        assertThat(lists(".items[*]")).isEqualTo("[]");

        executeAsSuperuser("INSERT INTO organizer.checklist_item (id, checklist_id, item_text, position, checked)"
                + " SELECT gen_random_uuid(), '" + list + "', 'n', i, FALSE FROM generate_series(1, 200) i");
        assertThat(changeItem(list, newId(), "{\"text\":\"Za dużo\"}")).isEqualTo("too_many");
        assertThat(lists(".items.size()")).isEqualTo("[200]");
    }

    @Test
    void changesOnlyItemsOfTheGivenList() throws SQLException {
        String list = keepList("Zakupy", "ONE_TIME");
        String other = keepList("Inna", "ONE_TIME");
        String item = newId();
        changeItem(other, item, "{\"text\":\"Mleko\"}");

        changeItem(list, item, "{\"text\":\"Cudza\",\"checked\":true}");

        assertThat(lists(".items[*].text")).isEqualTo("[\"Mleko\"]");
        assertThat(lists(".items[*].checked")).isEqualTo("[false]");
    }

    @Test
    void showsNoListsToAPhoneThatIsNotConnected() throws SQLException {
        String list = keepList("Zakupy", "ONE_TIME");

        assertThat(listsWith(WRONG_KEY, "$")).isEqualTo("[{\"status\": \"disconnected\"}]");
        assertThat(changeListWith(WRONG_KEY, list, "{}")).isEqualTo("disconnected");
        String archive = "SELECT archive_phone_checklist(?::uuid, ?, ?::uuid, true, current_date)";
        assertThat(answerTo("anon", archive, PHONE_ID, WRONG_KEY, list)).isEqualTo("disconnected");
        assertThat(lists(".name")).isEqualTo("[\"Zakupy\"]");
    }

    @Test
    void plansATaskReadOnThePhoneAtOnce() throws SQLException {
        String plan = "{\"title\": \"Prąd\", \"description\": \"Licznik 2\", \"dueDate\": \"2027-01-15\","
                + " \"dueTime\": null, \"recurrence\": \"FIXED\", \"everyCount\": 2, \"everyUnit\": \"MONTH\","
                + " \"quietAtNight\": false, \"reminder\": {\"beforeCount\": 2, \"beforeUnit\": \"DAY\","
                + " \"beforeMinutes\": null, \"repeatEveryDays\": 1, \"repeatEveryMinutes\": null}}";

        assertThat(plan("prąd co 2 miesiące 15", plan)).isEqualTo("added");
        assertThat(plan("prąd co 2 miesiące 15", plan)).isEqualTo("added");

        String stored =
                "SELECT string_agg(concat_ws(' ', title, description, due_date, due_time, recurrence, every_count,"
                        + " every_unit, scheduled_on, fixed_day, remind_before_count, remind_before_unit, remind_every_days,"
                        + " finished), ',') FROM organizer.task";
        assertThat(answerTo(OWNER, stored))
                .isEqualTo("Prąd Licznik 2 2027-01-15 FIXED 2 MONTH 2027-01-15 15 2 DAY 1 f");
        assertThat(answerTo(OWNER, "SELECT count(*) FROM organizer.phone_task")).isEqualTo("0");
        assertThat(agenda("$.tasks[*].title")).isEqualTo("[\"Prąd\"]");
        assertThat(agenda("$.waiting[*]")).isEqualTo("[]");
    }

    @Test
    void plansRemindersByTheClockTheWayTheComputerKeepsThem() throws SQLException {
        String plan = "{\"title\": \"Paczka\", \"description\": \"\", \"dueDate\": \"2026-12-19\","
                + " \"dueTime\": \"18:00\", \"recurrence\": \"NONE\", \"everyCount\": null,"
                + " \"everyUnit\": null, \"quietAtNight\": false, \"reminder\": {\"beforeCount\": 0,"
                + " \"beforeUnit\": \"DAY\", \"beforeMinutes\": 180, \"repeatEveryDays\": null,"
                + " \"repeatEveryMinutes\": 10}}";

        assertThat(plan("jutro 18 paczka przypomnij 3h wcześniej, potem co 10 minut", plan))
                .isEqualTo("added");

        String stored =
                "SELECT concat_ws(' ', due_time, remind_before_count, remind_before_unit, remind_before_minutes,"
                        + " remind_every_days, remind_every_minutes, scheduled_on) FROM organizer.task";
        assertThat(answerTo(OWNER, stored)).isEqualTo("18:00:00 0 DAY 180 1 10");
    }

    @Test
    void plansATaskRepeatedEveryFewHoursQuietAtNight() throws SQLException {
        String plan = "{\"title\": \"Krople\", \"description\": \"\", \"dueDate\": \"2026-12-18\","
                + " \"dueTime\": \"10:00\", \"recurrence\": \"FIXED\", \"everyCount\": 3, \"everyUnit\": \"HOUR\","
                + " \"quietAtNight\": true, \"reminder\": {\"beforeCount\": 0, \"beforeUnit\": \"DAY\"}}";

        assertThat(plan("krople co 3 godziny nie w nocy", plan)).isEqualTo("added");

        String stored = "SELECT concat_ws(' ', quiet_at_night, scheduled_on, fixed_day) FROM organizer.task";
        assertThat(answerTo(OWNER, stored)).isEqualTo("t");
    }

    @Test
    void leavesAPlanThatDoesNotFitToBeCheckedOnTheComputer() throws SQLException {
        String hoursWithoutTime = "{\"title\": \"Leki\", \"description\": \"\", \"dueDate\": \"2026-12-18\","
                + " \"dueTime\": null, \"recurrence\": \"FIXED\", \"everyCount\": 8, \"everyUnit\": \"HOUR\","
                + " \"quietAtNight\": false, \"reminder\": null}";
        String clockWithoutTime = "{\"title\": \"Basen\", \"description\": \"\", \"dueDate\": \"2026-12-18\","
                + " \"dueTime\": null, \"recurrence\": \"NONE\", \"reminder\": {\"beforeCount\": 0,"
                + " \"beforeUnit\": \"DAY\", \"beforeMinutes\": 60}}";
        String untitled = "{\"title\": \" \", \"recurrence\": \"NONE\"}";

        assertThat(plan("leki co 8 godzin", hoursWithoutTime)).isEqualTo("added");
        assertThat(planAs(UUID.randomUUID().toString(), "basen", clockWithoutTime))
                .isEqualTo("added");
        assertThat(planAs(UUID.randomUUID().toString(), "coś", untitled)).isEqualTo("added");
        assertThat(planAs(UUID.randomUUID().toString(), "coś innego", "not json"))
                .isEqualTo("added");

        assertThat(answerTo(OWNER, "SELECT count(*) FROM organizer.task")).isEqualTo("0");
        assertThat(answerTo(OWNER, "SELECT count(*) FROM organizer.phone_task")).isEqualTo("4");
    }

    @Test
    void refusesToPlanForAPhoneThatIsNotConnected() throws SQLException {
        String call = "SELECT plan_phone_task(?::uuid, ?, ?::uuid, ?, ?, ?::timestamp, ?)";
        String plan = "{\"title\": \"Paczka\", \"recurrence\": \"NONE\"}";

        assertThat(answerTo("anon", call, PHONE_ID, WRONG_KEY, taskId, "paczka", "", WRITTEN_AT, plan))
                .isEqualTo("disconnected");
        assertThat(answerTo(OWNER, "SELECT count(*) FROM organizer.task")).isEqualTo("0");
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
    void tellsThePhoneWhichRemindersAreImportant() throws SQLException {
        keepTask("Tabletki", dueAtSix(today), ONE_OFF);
        executeAsSuperuser("UPDATE organizer.task SET remind_before_count = 0, remind_before_unit = 'DAY'");
        assertThat(agenda("$.tasks[*].reminder.important")).isEqualTo("[false]");

        executeAsSuperuser("UPDATE organizer.task SET remind_important = TRUE");

        assertThat(agenda("$.tasks[*].reminder.important")).isEqualTo("[true]");
    }

    @Test
    void tellsThePhoneAboutRemindersByTheClockAndQuietHours() throws SQLException {
        keepTask("Mechanik", dueAtSix(today), ONE_OFF);
        executeAsSuperuser("UPDATE organizer.task SET remind_before_count = 0, remind_before_unit = 'DAY',"
                + " remind_before_minutes = 180, remind_every_days = 1, remind_every_minutes = 60");

        assertThat(agenda("$.tasks[*].reminder.beforeMinutes")).isEqualTo("[180]");
        assertThat(agenda("$.tasks[*].reminder.repeatEveryMinutes")).isEqualTo("[60]");
        assertThat(agenda("$.tasks[*].reminder.count")).isEqualTo("[0]");
        assertThat(agenda("$.tasks[*].reminder.repeatEveryDays")).isEqualTo("[1]");
        assertThat(agenda("$.quietHours.from")).isEqualTo("[\"22:00\"]");
        assertThat(agenda("$.quietHours.to")).isEqualTo("[\"08:00\"]");
    }

    @Test
    void sendsNoQuietHoursWhenTheyAreOff() throws SQLException {
        executeAsSuperuser("UPDATE organizer.reminder_setting SET quiet = FALSE");

        assertThat(agenda("$.quietHours")).isEqualTo("[null]");

        executeAsSuperuser("UPDATE organizer.reminder_setting SET quiet = TRUE");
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
    void changesOnlyTheHourAndKeepsTheSchedule() throws SQLException {
        String schedule = " " + today + " " + today.getDayOfMonth() + " false";
        keepTask("Czynsz", dueOn(today), monthlyFromToday);

        assertThat(reschedule(dueOn(today), dueAtSix(today))).isEqualTo("moved");
        assertThat(reschedule(dueOn(today), dueAtSix(today))).isEqualTo("moved");
        assertThat(place()).isEqualTo(today + " 18:00" + schedule);

        assertThat(reschedule(dueAtSix(today), dueOn(today))).isEqualTo("moved");
        assertThat(place()).isEqualTo(today + " -" + schedule);
    }

    @Test
    void movesTheDateWithTheHourAndBringsBothBack() throws SQLException {
        LocalDate later = today.plusDays(3);
        String oldSchedule = "'" + today + "', " + today.getDayOfMonth();
        keepTask("Czynsz", dueAtSix(today), monthlyFromToday);

        assertThat(reschedule(dueAtSix(today), "'" + later + "', '07:30'")).isEqualTo("moved");
        assertThat(place()).isEqualTo(later + " 07:30 " + today + " " + today.getDayOfMonth() + " false");

        assertThat(undoReschedule("'" + later + "', '07:30'", dueAtSix(today), oldSchedule))
                .isEqualTo("moved");
        assertThat(undoReschedule("'" + later + "', '07:30'", dueAtSix(today), oldSchedule))
                .isEqualTo("moved");
        assertThat(place()).isEqualTo(today + " 18:00 " + today + " " + today.getDayOfMonth() + " false");
    }

    @Test
    void givesATaskWithoutADateBothAndTakesThemBack() throws SQLException {
        keepTask("Kran", NO_DATE, ONE_OFF);

        assertThat(reschedule(NO_DATE, dueAtSix(today))).isEqualTo("moved");
        assertThat(place()).isEqualTo(today + " 18:00 - - false");

        assertThat(undoReschedule(dueAtSix(today), NO_DATE, NO_DATE)).isEqualTo("moved");
        assertThat(place()).isEqualTo("- - - - false");
    }

    @Test
    void leavesTheHourThatChangedOnTheComputer() throws SQLException {
        keepTask("Paczka", dueAtSix(today), ONE_OFF);

        assertThat(reschedule(dueOn(today), "'" + today + "', '07:30'")).isEqualTo("changed");
        assertThat(undoReschedule(dueOn(today), "'" + today + "', '07:30'", NO_DATE))
                .isEqualTo("changed");
        assertThat(reschedule(dueAtSix(today), "NULL, '07:30'")).isEqualTo("wrong_task");
        assertThat(reschedule(dueAtSix(today), "'" + today + "', '07:30:12'")).isEqualTo("wrong_task");
        assertThat(rescheduleWith(WRONG_KEY, dueAtSix(today), dueOn(today))).isEqualTo("disconnected");

        assertThat(place()).isEqualTo(today + " 18:00 - - false");
    }

    @Test
    void changesTheDescriptionUnlessTheComputerChangedItFirst() throws SQLException {
        keepTask("Paczka", dueOn(today), ONE_OFF);

        assertThat(describe("", "  Kod 1234\r\nPaczkomat ")).isEqualTo("saved");
        assertThat(describe("", "Kod 1234\nPaczkomat")).isEqualTo("saved");
        assertThat(describe("", "Inny kod")).isEqualTo("changed");
        assertThat(describeWith(WRONG_KEY, "Kod 1234\nPaczkomat", "")).isEqualTo("disconnected");
        assertThat(describe("Kod 1234\nPaczkomat", "p".repeat(4001))).isEqualTo("wrong_task");
        assertThat(agenda("$.tasks[0].description")).isEqualTo("[\"Kod 1234\\nPaczkomat\"]");

        assertThat(describe("Kod 1234\nPaczkomat", null)).isEqualTo("saved");
        assertThat(agenda("$.tasks[0].description")).isEqualTo("[\"\"]");
    }

    @Test
    void keepsTheDescriptionWrittenWithASentence() throws SQLException {
        assertThat(writeDescribed("paczka", "p".repeat(3001))).isEqualTo("wrong_task");
        assertThat(writeDescribed("paczka", " Kod 1234 ")).isEqualTo("added");
        assertThat(writeDescribed("paczka", " Kod 1234 ")).isEqualTo("added");

        String stored = "SELECT string_agg(written_text || '|' || description, ',') FROM organizer.phone_task";
        assertThat(answerTo(OWNER, stored)).isEqualTo("paczka|Kod 1234");
    }

    @Test
    void countsFromTheDayOfDoingWhenTheTaskRepeatsAfterDone() throws SQLException {
        LocalDate late = today.minusDays(4);
        keepTask("Kwiaty", dueOn(late), "'AFTER_DONE', 10, 'DAY', NULL, NULL");

        assertThat(complete(late)).isEqualTo("done");

        assertThat(place()).isEqualTo(today.plusDays(10) + " - - - false");
    }

    @Test
    void comesBackTwelveHoursLaterWhenDoneOnThePhone() throws SQLException {
        keepTask("Leki", dueAtSix(today), "'FIXED', 12, 'HOUR', NULL, NULL");

        assertThat(agenda("$.tasks[*].recurrence")).isEqualTo("[null]");
        assertThat(agenda("$.tasks[*].nextDate")).isEqualTo("[\"" + today.plusDays(1) + "\"]");
        assertThat(agenda("$.tasks[*].nextTime")).isEqualTo("[\"06:00\"]");
        assertThat(agenda("$.tasks[*].hourlyRecurrence.count")).isEqualTo("[12]");
        assertThat(complete(today)).isEqualTo("done");

        assertThat(place()).isEqualTo(today.plusDays(1) + " 06:00 - - false");
    }

    @Test
    void comesBackInTheMorningWhenDoneOnThePhoneAndQuietAtNight() throws SQLException {
        keepTask("Krople do oczu", "'" + today + "', '20:00'", "'FIXED', 3, 'HOUR', NULL, NULL");
        executeAsSuperuser("UPDATE organizer.task SET quiet_at_night = TRUE");

        assertThat(agenda("$.tasks[*].quietAtNight")).isEqualTo("[true]");
        assertThat(agenda("$.tasks[*].nextDate")).isEqualTo("[\"" + today.plusDays(1) + "\"]");
        assertThat(agenda("$.tasks[*].nextTime")).isEqualTo("[\"08:00\"]");
        assertThat(complete(today)).isEqualTo("done");

        assertThat(place()).isEqualTo(today.plusDays(1) + " 08:00 - - false");
    }

    @Test
    void comesBackAtNightOnThePhoneWhenTheNightIsOff() throws SQLException {
        keepTask("Krople do oczu", "'" + today + "', '20:00'", "'FIXED', 3, 'HOUR', NULL, NULL");
        executeAsSuperuser("UPDATE organizer.task SET quiet_at_night = TRUE");
        executeAsSuperuser("UPDATE organizer.reminder_setting SET quiet = FALSE");

        assertThat(complete(today)).isEqualTo("done");
        executeAsSuperuser("UPDATE organizer.reminder_setting SET quiet = TRUE");

        assertThat(place()).isEqualTo(today + " 23:00 - - false");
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
                "undo_phone_move(NULL::uuid, NULL, NULL::uuid, NULL::date, NULL::date, NULL::date, NULL::integer)",
                "write_phone_task(NULL::uuid, NULL, NULL::uuid, NULL, NULL, NULL::timestamp)",
                "plan_phone_task(NULL::uuid, NULL, NULL::uuid, NULL, NULL, NULL::timestamp, NULL)",
                "describe_phone_task(NULL::uuid, NULL, NULL::uuid, NULL, NULL)",
                "reschedule_phone_task(NULL::uuid, NULL, NULL::uuid, NULL::date, NULL::time, NULL::date, NULL::time,"
                        + " NULL::boolean)",
                "undo_phone_reschedule(NULL::uuid, NULL, NULL::uuid, NULL::date, NULL::time, NULL::date, NULL::time,"
                        + " NULL::date, NULL::integer)");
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
