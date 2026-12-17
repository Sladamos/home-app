package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.TaskId;

public record CompletionKey(TaskId taskId, CompletionId completionId) {}
