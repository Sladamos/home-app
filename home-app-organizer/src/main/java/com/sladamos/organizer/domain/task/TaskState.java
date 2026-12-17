package com.sladamos.organizer.domain.task;

import java.util.Optional;

public record TaskState(Optional<TaskSchedule> schedule, boolean finished) {}
