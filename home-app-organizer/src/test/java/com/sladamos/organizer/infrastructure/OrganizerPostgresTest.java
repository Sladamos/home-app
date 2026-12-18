package com.sladamos.organizer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.CompletionTime;
import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionOperations;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(classes = HomeApp.class)
@Testcontainers
class OrganizerPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    private static final LocalDate DECEMBER_15 = LocalDate.of(2026, 12, 15);

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskCompletionRepository taskCompletionRepository;

    @Autowired
    private OrganizerContentsRepository organizerContentsRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionOperations transactionOperations;

    private Task savedTask() {
        TaskDetails details = new TaskDetails(new TaskTitle("Zapłacić za prąd"), new TaskDescription("opis"));
        TaskDue due = new TaskDue(DECEMBER_15, Optional.of(LocalTime.of(18, 0)));
        Interval everyTwoMonths = new Interval(2, PeriodUnit.MONTH);
        TaskRecurrence recurrence = new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(everyTwoMonths));
        TaskReminder reminder = new TaskReminder(new ReminderLead(3, PeriodUnit.DAY), Optional.of(1));
        TaskTiming timing = new TaskTiming(Optional.of(due), recurrence, Optional.of(reminder));
        Task task = new Task(new TaskId(UUID.randomUUID()), details, timing);
        taskRepository.save(task);
        return task;
    }

    private void replaceInTransaction(OrganizerContents contents) {
        transactionOperations.executeWithoutResult(status -> organizerContentsRepository.replace(contents));
    }

    @Test
    void keepsATaskOnPostgres() {
        Task saved = savedTask();

        assertThat(taskRepository.findById(saved.id())).contains(saved);
        Task trashed = saved.trashed(DECEMBER_15);
        taskRepository.save(trashed);
        assertThat(taskRepository.trashed()).contains(trashed);
        assertThat(taskRepository.active()).doesNotContain(trashed);
        taskRepository.remove(saved.id());
        assertThat(taskRepository.findById(saved.id())).isEmpty();
    }

    @Test
    void replacesEverythingOnPostgres() {
        OrganizerContents empty = organizerContentsRepository.current();
        Task task = savedTask();
        CompletionTime time = new CompletionTime(DECEMBER_15, Instant.parse("2026-12-15T17:00:00Z"));
        TaskCompletion completion = task.completion(new CompletionId(UUID.randomUUID()), time);
        taskCompletionRepository.save(completion);
        OrganizerContents filled = organizerContentsRepository.current();

        replaceInTransaction(empty);
        assertThat(organizerContentsRepository.current()).isEqualTo(empty);
        replaceInTransaction(filled);
        assertThat(organizerContentsRepository.current()).isEqualTo(filled);

        replaceInTransaction(empty);
    }

    @Test
    void protectsEveryOrganizerTableFromThePublicApiOfTheCloud() {
        List<String> unprotected = jdbcTemplate.queryForList(
                "SELECT tablename FROM pg_tables WHERE NOT rowsecurity"
                        + " AND (schemaname = 'organizer' OR tablename = 'flyway_organizer_history')",
                String.class);
        Integer tables = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_tables WHERE schemaname = 'organizer'", Integer.class);

        assertThat(tables).isPositive();
        assertThat(unprotected).isEmpty();
    }
}
