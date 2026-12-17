package com.sladamos.organizer.domain.task;

import java.util.Optional;

public record TaskPlace(Optional<TaskDue> due, Optional<TaskSchedule> schedule) {}
