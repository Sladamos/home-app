package com.sladamos.organizer.domain.task;

import java.time.LocalDate;
import java.util.Optional;

public record TaskState(Optional<TaskSchedule> schedule, boolean finished, Optional<LocalDate> trashedOn) {

    public TaskState(Optional<TaskSchedule> schedule, boolean finished) {
        this(schedule, finished, Optional.empty());
    }

    public TaskState withSchedule(Optional<TaskSchedule> newSchedule) {
        return new TaskState(newSchedule, finished, trashedOn);
    }

    public TaskState trashed(LocalDate day) {
        return new TaskState(schedule, finished, Optional.of(day));
    }

    public TaskState restored() {
        return new TaskState(schedule, finished, Optional.empty());
    }
}
