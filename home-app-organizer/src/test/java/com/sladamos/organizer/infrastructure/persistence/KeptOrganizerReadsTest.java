package com.sladamos.organizer.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.app.HomeApp;
import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@Transactional
class KeptOrganizerReadsTest {

    private static final LocalDateTime NINE = LocalDateTime.of(2027, 1, 2, 9, 0);
    private static final LocalDateTime TEN = LocalDateTime.of(2027, 1, 2, 10, 0);

    @TestConfiguration
    static class ChangesOfTheTest {

        @Bean
        @Primary
        KnownOrganizerChanges knownOrganizerChanges() {
            return new KnownOrganizerChanges();
        }
    }

    @Autowired
    private KnownOrganizerChanges knownOrganizerChanges;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ShownReminderRepository shownReminderRepository;

    @AfterEach
    void forgetTheVersion() {
        knownOrganizerChanges.forget();
    }

    @Test
    void keepsTheActiveTasksUntilTheOrganizerChanges() {
        taskRepository.save(task("Kwiaty"));
        knownOrganizerChanges.changeTo(1);
        taskRepository.active();
        taskRepository.save(task("Tabletki"));

        List<String> kept = titlesOf(taskRepository.active());
        knownOrganizerChanges.changeTo(2);
        List<String> changed = titlesOf(taskRepository.active());

        assertThat(kept).containsExactly("Kwiaty");
        assertThat(changed).containsExactly("Kwiaty", "Tabletki");
    }

    @Test
    void readsTheActiveTasksEveryTimeWhenChangesAreNotTracked() {
        taskRepository.save(task("Kwiaty"));
        taskRepository.active();
        taskRepository.save(task("Tabletki"));

        assertThat(titlesOf(taskRepository.active())).containsExactly("Kwiaty", "Tabletki");
    }

    @Test
    void keepsShownRemindersUntilTheOrganizerChanges() {
        TaskId first = new TaskId(UUID.randomUUID());
        TaskId second = new TaskId(UUID.randomUUID());
        shownReminderRepository.markShown(first, NINE);
        knownOrganizerChanges.changeTo(1);
        shownReminderRepository.shownAt(first);
        shownReminderRepository.markShown(second, TEN);

        Optional<LocalDateTime> kept = shownReminderRepository.shownAt(second);
        knownOrganizerChanges.changeTo(2);
        Optional<LocalDateTime> changed = shownReminderRepository.shownAt(second);

        assertThat(kept).isEmpty();
        assertThat(changed).contains(TEN);
        assertThat(shownReminderRepository.shownAt(first)).contains(NINE);
    }

    @Test
    void readsShownRemindersEveryTimeWhenChangesAreNotTracked() {
        TaskId taskId = new TaskId(UUID.randomUUID());
        shownReminderRepository.markShown(taskId, NINE);
        shownReminderRepository.shownAt(taskId);
        shownReminderRepository.markShown(taskId, TEN);

        assertThat(shownReminderRepository.shownAt(taskId)).contains(TEN);
    }

    private Task task(String title) {
        TaskDetails details = new TaskDetails(new TaskTitle(title), new TaskDescription(""));
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.empty(), once, Optional.empty());
        return new Task(new TaskId(UUID.randomUUID()), details, timing);
    }

    private List<String> titlesOf(List<Task> tasks) {
        return tasks.stream().map(task -> task.details().title().value()).toList();
    }
}
