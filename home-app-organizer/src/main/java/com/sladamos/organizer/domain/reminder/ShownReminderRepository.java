package com.sladamos.organizer.domain.reminder;

import com.sladamos.organizer.domain.task.TaskId;
import java.time.LocalDateTime;

public interface ShownReminderRepository {

    ShownReminders<TaskId> shown();

    void markShown(TaskId taskId, LocalDateTime time);
}
