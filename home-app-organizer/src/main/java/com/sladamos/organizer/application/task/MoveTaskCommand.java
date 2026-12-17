package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.MoveScope;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;

public record MoveTaskCommand(TaskId id, TaskDue due, MoveScope scope) {}
