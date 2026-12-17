package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.contents.OrganizerContentsRepository;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskCompletionRepository;
import com.sladamos.organizer.domain.task.TaskRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaOrganizerContentsRepository implements OrganizerContentsRepository {

    private static final List<String> STATEMENTS_CLEARING_TABLES = List.of(
            "DELETE FROM organizer.shown_reminder",
            "DELETE FROM organizer.task_completion",
            "DELETE FROM organizer.task");

    private final EntityManager entityManager;
    private final TaskRepository taskRepository;
    private final TaskCompletionRepository taskCompletionRepository;
    private final ReminderSettingsRepository reminderSettingsRepository;

    public JpaOrganizerContentsRepository(
            EntityManager entityManager,
            TaskRepository taskRepository,
            TaskCompletionRepository taskCompletionRepository,
            ReminderSettingsRepository reminderSettingsRepository) {
        this.entityManager = entityManager;
        this.taskRepository = taskRepository;
        this.taskCompletionRepository = taskCompletionRepository;
        this.reminderSettingsRepository = reminderSettingsRepository;
    }

    @Override
    public OrganizerContents current() {
        List<Task> tasks = taskRepository.all();
        List<TaskCompletion> completions = taskCompletionRepository.all();
        ReminderSettings settings = reminderSettingsRepository.current();
        return new OrganizerContents(tasks, completions, settings);
    }

    @Override
    public void replace(OrganizerContents contents) {
        entityManager.flush();
        STATEMENTS_CLEARING_TABLES.forEach(
                statement -> entityManager.createNativeQuery(statement).executeUpdate());
        entityManager.clear();
        contents.tasks().forEach(taskRepository::save);
        contents.completions().forEach(taskCompletionRepository::save);
        reminderSettingsRepository.save(contents.settings());
        entityManager.flush();
    }
}
