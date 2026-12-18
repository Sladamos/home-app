package com.sladamos.organizer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.organizer.application.backup.OrganizerBackupFormat;
import com.sladamos.organizer.application.backup.OrganizerBackupService;
import com.sladamos.organizer.application.task.OrganizerTrashService;
import com.sladamos.organizer.application.task.TaskViewMapper;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import com.sladamos.organizer.infrastructure.backup.OrganizerBackupFolder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@Transactional
class OrganizerMaintenanceSchedulerTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-17T03:35:00Z"), ZoneOffset.UTC);

    @TempDir
    private Path folder;

    @Autowired
    private OrganizerContentsRepository organizerContentsRepository;

    @Autowired
    private OrganizerBackupFormat organizerBackupFormat;

    @Autowired
    private TaskRepository taskRepository;

    private TaskId expired;
    private TaskId recent;

    @BeforeEach
    void putTwoTasksInTheTrash() {
        taskRepository.all().stream().map(Task::id).forEach(taskRepository::remove);
        expired = trashedOn(LocalDate.of(2026, 11, 17));
        recent = trashedOn(LocalDate.of(2026, 11, 18));
    }

    private TaskId trashedOn(LocalDate day) {
        TaskId id = new TaskId(UUID.randomUUID());
        TaskDetails details = new TaskDetails(new TaskTitle("Kurtka"), new TaskDescription(""));
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.empty(), once, Optional.empty());
        Task task = new Task(id, details, timing).trashed(day);
        taskRepository.save(task);
        return id;
    }

    private void runMaintenanceKeepingIn(Path directory) {
        OrganizerBackupService organizerBackupService = new OrganizerBackupService(
                organizerContentsRepository, organizerBackupFormat, new OrganizerBackupFolder(directory), clock);
        OrganizerTrashService organizerTrashService =
                new OrganizerTrashService(taskRepository, new TaskViewMapper(), clock);
        new OrganizerMaintenanceScheduler(organizerBackupService, organizerTrashService).runMaintenance();
    }

    @Test
    void backsUpEverythingBeforeItPurgesTasksOlderThanThirtyDays() throws IOException {
        OrganizerContents before = organizerContentsRepository.current();

        runMaintenanceKeepingIn(folder);

        byte[] content = Files.readAllBytes(folder.resolve("organizer-20261217-033500.json"));
        assertThat(organizerBackupFormat.read(content).contents()).isEqualTo(before);
        assertThat(taskRepository.findById(expired)).isEmpty();
        assertThat(taskRepository.findById(recent)).isPresent();
    }

    @Test
    void purgesNothingWhenTheBackupFails() throws IOException {
        Path file = Files.writeString(folder.resolve("taken"), "a file, not a folder");

        runMaintenanceKeepingIn(file);

        assertThat(taskRepository.findById(expired)).isPresent();
    }
}
