package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerTrashService {

    private final TaskRepository taskRepository;
    private final TaskViewMapper taskViewMapper;
    private final Clock clock;

    public OrganizerTrashService(
            TaskRepository taskRepository, TaskViewMapper taskViewMapper, @Qualifier("organizerClock") Clock clock) {
        this.taskRepository = taskRepository;
        this.taskViewMapper = taskViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedTaskView> all() {
        return taskRepository.trashed().stream()
                .map(taskViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(TaskId id) {
        Task task = taskRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Task trashed = task.trashed(today);
        taskRepository.save(trashed);
    }

    public void restore(TaskId id) {
        Task task = taskRepository.get(id);
        Task restored = task.restored();
        taskRepository.save(restored);
    }

    public void empty() {
        List<Task> trashed = taskRepository.trashed();
        trashed.forEach(this::removeForGood);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Task> trashed = taskRepository.trashed();
        trashed.stream().filter(task -> task.isDueForPurge(today)).forEach(this::removeForGood);
    }

    private void removeForGood(Task task) {
        taskRepository.remove(task.id());
    }
}
