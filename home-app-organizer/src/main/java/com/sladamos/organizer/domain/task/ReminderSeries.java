package com.sladamos.organizer.domain.task;

import java.time.Duration;
import java.time.LocalDateTime;

public record ReminderSeries(LocalDateTime first, Duration step) {

    public LocalDateTime latestUntil(LocalDateTime now) {
        long steps = Duration.between(first, now).dividedBy(step);
        return first.plus(step.multipliedBy(steps));
    }
}
