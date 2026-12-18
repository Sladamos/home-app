package com.sladamos.organizer.domain.reminder;

import com.sladamos.organizer.domain.task.TaskId;
import java.time.LocalDateTime;
import java.util.Optional;

public interface ShownReminderRepository {

    Optional<LocalDateTime> shownAt(TaskId taskId);

    void markShown(TaskId taskId, LocalDateTime time);
}
