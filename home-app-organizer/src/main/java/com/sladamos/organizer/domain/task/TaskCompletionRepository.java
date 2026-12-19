package com.sladamos.organizer.domain.task;

import java.util.List;
import java.util.Optional;

public interface TaskCompletionRepository {

    List<TaskCompletion> all();

    Optional<TaskCompletion> findById(CompletionId id);

    List<TaskCompletion> allOf(TaskId taskId);

    Optional<TaskCompletion> newestOf(TaskId taskId);

    void save(TaskCompletion completion);

    void remove(CompletionId id);
}
