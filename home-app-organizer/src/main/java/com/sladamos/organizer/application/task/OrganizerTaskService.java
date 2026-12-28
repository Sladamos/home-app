package com.sladamos.organizer.application.task;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.phone.PhoneTaskId;
import com.sladamos.organizer.domain.phone.PhoneTaskRepository;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerTaskService {

    private final TaskRepository taskRepository;
    private final PhoneTaskRepository phoneTaskRepository;
    private final TaskViewMapper taskViewMapper;
    private final Clock clock;

    public OrganizerTaskService(
            TaskRepository taskRepository,
            PhoneTaskRepository phoneTaskRepository,
            TaskViewMapper taskViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.taskRepository = taskRepository;
        this.phoneTaskRepository = phoneTaskRepository;
        this.taskViewMapper = taskViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TaskView> all() {
        LocalDateTime now = LocalDateTime.now(clock);
        return taskRepository.active().stream()
                .map(task -> taskViewMapper.viewOf(task, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskView task(TaskId id) {
        Task task = taskRepository.get(id);
        LocalDateTime now = LocalDateTime.now(clock);
        return taskViewMapper.viewOf(task, now);
    }

    public PutOutcome put(PutTaskCommand command) {
        Optional<Task> existing = taskRepository.findById(command.id());
        Task task = existing.map(known -> known.edited(command.details(), command.timing()))
                .orElseGet(() -> new Task(command.id(), command.details(), command.timing()));
        taskRepository.save(task);
        PhoneTaskId phoneTaskId = new PhoneTaskId(command.id().value());
        phoneTaskRepository.remove(phoneTaskId);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void move(MoveTaskCommand command) {
        Task task = taskRepository.get(command.id());
        Task moved = task.moved(command.due(), command.scope());
        taskRepository.save(moved);
    }
}
