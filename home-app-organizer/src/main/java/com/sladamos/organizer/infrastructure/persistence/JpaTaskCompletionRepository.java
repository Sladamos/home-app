package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaTaskCompletionRepository implements TaskCompletionRepository {

    private final TaskCompletionJpaEntityRepository taskCompletionJpaEntityRepository;
    private final TaskCompletionPersistenceMapper taskCompletionPersistenceMapper;

    public JpaTaskCompletionRepository(
            TaskCompletionJpaEntityRepository taskCompletionJpaEntityRepository,
            TaskCompletionPersistenceMapper taskCompletionPersistenceMapper) {
        this.taskCompletionJpaEntityRepository = taskCompletionJpaEntityRepository;
        this.taskCompletionPersistenceMapper = taskCompletionPersistenceMapper;
    }

    @Override
    public List<TaskCompletion> all() {
        return taskCompletionJpaEntityRepository.findAllByOrderByDoneOnDescRecordedAtDescEntryNumberDesc().stream()
                .map(taskCompletionPersistenceMapper::toCompletion)
                .toList();
    }

    @Override
    public Optional<TaskCompletion> findById(CompletionId id) {
        return taskCompletionJpaEntityRepository
                .findById(id.value())
                .map(taskCompletionPersistenceMapper::toCompletion);
    }

    @Override
    public List<TaskCompletion> allOf(TaskId taskId) {
        return taskCompletionJpaEntityRepository
                .findAllByTaskIdOrderByRecordedAtDescEntryNumberDesc(taskId.value())
                .stream()
                .map(taskCompletionPersistenceMapper::toCompletion)
                .toList();
    }

    @Override
    public Optional<TaskCompletion> newestOf(TaskId taskId) {
        return taskCompletionJpaEntityRepository
                .findFirstByTaskIdOrderByRecordedAtDescEntryNumberDesc(taskId.value())
                .map(taskCompletionPersistenceMapper::toCompletion);
    }

    @Override
    public void save(TaskCompletion completion) {
        TaskCompletionJpaEntity entity = taskCompletionPersistenceMapper.toEntity(completion);
        taskCompletionJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(CompletionId id) {
        taskCompletionJpaEntityRepository.deleteById(id.value());
    }
}
