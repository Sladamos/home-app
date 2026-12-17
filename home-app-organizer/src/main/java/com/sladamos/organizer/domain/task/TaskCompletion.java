package com.sladamos.organizer.domain.task;

import java.time.LocalDate;
import java.util.Optional;

public record TaskCompletion(CompletionId id, TaskId taskId, CompletionTime time, TaskPlace place) {

    public LocalDate doneOn() {
        return time.doneOn();
    }

    public Optional<TaskDue> due() {
        return place.due();
    }
}
