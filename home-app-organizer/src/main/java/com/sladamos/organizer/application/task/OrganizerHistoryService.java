package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The newest completion of a task that still lives is never removed, only forgotten: the task counts its next date and
 * the last time it was done from it.
 */
@Service
@Transactional
public class OrganizerHistoryService {

    private final TaskRepository taskRepository;
    private final TaskCompletionRepository taskCompletionRepository;
    private final TaskViewMapper taskViewMapper;
    private final Clock clock;

    public OrganizerHistoryService(
            TaskRepository taskRepository,
            TaskCompletionRepository taskCompletionRepository,
            TaskViewMapper taskViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.taskRepository = taskRepository;
        this.taskCompletionRepository = taskCompletionRepository;
        this.taskViewMapper = taskViewMapper;
        this.clock = clock;
    }

    public CompletionView forget(ForgetCompletionCommand command) {
        CompletionKey key = command.key();
        LocalDate today = LocalDate.now(clock);
        TaskCompletion completion = taskCompletionRepository
                .findById(key.completionId())
                .filter(known -> known.taskId().equals(key.taskId()))
                .orElseThrow(() -> new OrganizerNotFoundException("organizer.completion.notFound"));
        TaskCompletion changed = command.forgotten() ? completion.forgotten(today) : completion.remembered();
        taskCompletionRepository.save(changed);
        return taskViewMapper.viewOf(changed);
    }

    public void clearBefore(LocalDate day) {
        List<TaskCompletion> old = completionsOfActiveTasks().stream()
                .filter(completion -> completion.wasDoneBefore(day))
                .toList();
        old.forEach(this::removeForGood);
    }

    public void purgeForgotten() {
        LocalDate today = LocalDate.now(clock);
        List<TaskCompletion> forgotten = completionsOfActiveTasks().stream()
                .filter(completion -> completion.wasForgottenBefore(today))
                .toList();
        forgotten.forEach(this::removeForGood);
    }

    private List<TaskCompletion> completionsOfActiveTasks() {
        Set<TaskId> activeTasks = taskRepository.active().stream().map(Task::id).collect(Collectors.toSet());
        return taskCompletionRepository.all().stream()
                .filter(completion -> activeTasks.contains(completion.taskId()))
                .toList()
                .reversed();
    }

    private void removeForGood(TaskCompletion completion) {
        List<TaskCompletion> completions = taskCompletionRepository.allOf(completion.taskId());
        boolean newest = completions.getFirst().id().equals(completion.id());
        if (!newest) {
            taskCompletionRepository.remove(completion.id());
            return;
        }
        Task task = taskRepository.get(completion.taskId());
        if (task.finished() && completions.size() == 1) {
            taskRepository.remove(task.id());
            return;
        }
        LocalDate today = LocalDate.now(clock);
        TaskCompletion forgotten = completion.forgotten(today);
        taskCompletionRepository.save(forgotten);
    }
}
