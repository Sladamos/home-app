package com.sladamos.organizer.domain.reminder;

import com.sladamos.organizer.domain.task.TaskId;
import java.time.LocalDate;
import java.util.Optional;

public interface ShownReminderRepository {

    Optional<LocalDate> shownOn(TaskId taskId);

    void markShown(TaskId taskId, LocalDate day);
}
