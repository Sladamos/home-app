package com.sladamos.organizer.application.task;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.CompletionTime;
import com.sladamos.organizer.domain.task.DoneMoment;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerCompletionService {

    private final TaskRepository taskRepository;
    private final TaskCompletionRepository taskCompletionRepository;
    private final TaskViewMapper taskViewMapper;
    private final ReminderSettingsRepository reminderSettingsRepository;
    private final Clock clock;

    public OrganizerCompletionService(
            TaskRepository taskRepository,
            TaskCompletionRepository taskCompletionRepository,
            TaskViewMapper taskViewMapper,
            ReminderSettingsRepository reminderSettingsRepository,
            @Qualifier("organizerClock") Clock clock) {
        this.taskRepository = taskRepository;
        this.taskCompletionRepository = taskCompletionRepository;
        this.taskViewMapper = taskViewMapper;
        this.reminderSettingsRepository = reminderSettingsRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CompletionView> all() {
        Set<TaskId> activeTasks = taskRepository.active().stream().map(Task::id).collect(Collectors.toSet());
        return taskCompletionRepository.all().stream()
                .filter(completion -> activeTasks.contains(completion.taskId()))
                .map(taskViewMapper::viewOf)
                .toList();
    }

    public PutOutcome complete(CompleteTaskCommand command) {
        CompletionKey key = command.key();
        Task task = taskRepository.get(key.taskId());
        Optional<TaskCompletion> known = taskCompletionRepository.findById(key.completionId());
        if (known.isPresent()) {
            return PutOutcome.ALREADY_EXISTED;
        }
        CompletionTime time = new CompletionTime(command.doneOn(), clock.instant());
        TaskCompletion completion = task.completion(key.completionId(), time);
        LocalDateTime doneAt = command.doneOn().atTime(LocalTime.now(clock));
        QuietHours night = reminderSettingsRepository.current().quietHours();
        Task completed = task.completed(new DoneMoment(doneAt, night), command.next());
        taskRepository.save(completed);
        taskCompletionRepository.save(completion);
        return PutOutcome.CREATED;
    }

    public void undo(CompletionKey key) {
        Optional<TaskCompletion> completion = taskCompletionRepository
                .findById(key.completionId())
                .filter(known -> known.taskId().equals(key.taskId()));
        if (completion.isEmpty()) {
            return;
        }
        CompletionId newest = taskCompletionRepository
                .newestOf(key.taskId())
                .map(TaskCompletion::id)
                .orElseThrow();
        if (!newest.equals(key.completionId())) {
            throw new OrganizerRuleViolationException("organizer.completion.notNewest");
        }
        Task task = taskRepository.get(key.taskId());
        Task undone = task.undone(completion.get());
        taskRepository.save(undone);
        taskCompletionRepository.remove(key.completionId());
    }
}
