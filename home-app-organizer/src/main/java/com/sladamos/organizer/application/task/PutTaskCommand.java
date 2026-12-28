package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskTiming;

public record PutTaskCommand(TaskId id, TaskDetails details, TaskTiming timing) {

    public PutTaskCommand {
        timing.requireHourForReminder();
        timing.requireHourForHours();
    }
}
