package com.sladamos.organizer.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.CompletionTime;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskRepository;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@Transactional
class JpaTaskCompletionRepositoryTest {

    private static final int COMPLETIONS = 8;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskCompletionRepository taskCompletionRepository;

    @Test
    void takesTheLastSavedOfCompletionsRecordedAtTheSameMoment() {
        Task task = savedTask();
        CompletionTime time = new CompletionTime(LocalDate.of(2026, 12, 19), Instant.parse("2026-12-19T10:00:00Z"));
        for (int saved = 0; saved < COMPLETIONS; saved++) {
            CompletionId id = new CompletionId(UUID.randomUUID());
            TaskCompletion completion = task.completion(id, time);
            taskCompletionRepository.save(completion);

            assertThat(taskCompletionRepository.newestOf(task.id())).contains(completion);
        }
    }

    private Task savedTask() {
        TaskDetails details = new TaskDetails(new TaskTitle("Kwiaty"), new TaskDescription(""));
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        TaskTiming timing = new TaskTiming(Optional.empty(), once, Optional.empty());
        Task task = new Task(new TaskId(UUID.randomUUID()), details, timing);
        taskRepository.save(task);
        return task;
    }
}
