package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaTaskRepository implements TaskRepository {

    private final TaskJpaEntityRepository taskJpaEntityRepository;
    private final TaskPersistenceMapper taskPersistenceMapper;
    private final OrganizerChanges organizerChanges;
    private final KeptRead<List<Task>> keptActive = new KeptRead<>();

    public JpaTaskRepository(
            TaskJpaEntityRepository taskJpaEntityRepository,
            TaskPersistenceMapper taskPersistenceMapper,
            OrganizerChanges organizerChanges) {
        this.taskJpaEntityRepository = taskJpaEntityRepository;
        this.taskPersistenceMapper = taskPersistenceMapper;
        this.organizerChanges = organizerChanges;
    }

    @Override
    public List<Task> all() {
        return taskJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(taskPersistenceMapper::toTask)
                .toList();
    }

    @Override
    public List<Task> active() {
        Optional<Long> version = organizerChanges.version();
        return keptActive.valueFor(version, this::readActive);
    }

    private List<Task> readActive() {
        return taskJpaEntityRepository.findAllByTrashedOnIsNullOrderByEntryNumber().stream()
                .map(taskPersistenceMapper::toTask)
                .toList();
    }

    @Override
    public List<Task> trashed() {
        return taskJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(taskPersistenceMapper::toTask)
                .toList();
    }

    @Override
    public Optional<Task> findById(TaskId id) {
        return taskJpaEntityRepository.findById(id.value()).map(taskPersistenceMapper::toTask);
    }

    @Override
    public Task get(TaskId id) {
        return findById(id).orElseThrow(() -> new OrganizerNotFoundException("organizer.task.notFound"));
    }

    @Override
    public void save(Task task) {
        UUID id = task.id().value();
        TaskJpaEntity entity = taskJpaEntityRepository.findById(id).orElseGet(() -> new TaskJpaEntity(id));
        taskPersistenceMapper.copy(task, entity);
        taskJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(TaskId id) {
        taskJpaEntityRepository.deleteById(id.value());
        taskJpaEntityRepository.flush();
    }
}
