package com.sladamos.organizer.domain.task;

import java.util.List;
import java.util.Optional;

public interface TaskRepository {

    List<Task> all();

    List<Task> active();

    List<Task> trashed();

    Optional<Task> findById(TaskId id);

    Task get(TaskId id);

    void save(Task task);

    void remove(TaskId id);
}
