package com.sladamos.organizer.domain.task;

import java.time.LocalDate;
import java.util.Optional;

public record TaskCompletion(
        CompletionId id, TaskId taskId, CompletionTime time, TaskPlace place, Optional<LocalDate> forgottenOn) {

    public TaskCompletion(CompletionId id, TaskId taskId, CompletionTime time, TaskPlace place) {
        this(id, taskId, time, place, Optional.empty());
    }

    public LocalDate doneOn() {
        return time.doneOn();
    }

    public Optional<TaskDue> due() {
        return place.due();
    }

    public boolean isForgotten() {
        return forgottenOn.isPresent();
    }

    public boolean wasForgottenBefore(LocalDate day) {
        return forgottenOn.filter(forgotten -> forgotten.isBefore(day)).isPresent();
    }

    public boolean wasDoneBefore(LocalDate day) {
        return doneOn().isBefore(day);
    }

    public TaskCompletion forgotten(LocalDate today) {
        return isForgotten() ? this : new TaskCompletion(id, taskId, time, place, Optional.of(today));
    }

    public TaskCompletion remembered() {
        return new TaskCompletion(id, taskId, time, place);
    }
}
