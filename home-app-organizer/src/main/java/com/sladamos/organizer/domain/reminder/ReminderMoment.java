package com.sladamos.organizer.domain.reminder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ReminderMoment(LocalDateTime now, ReminderSettings settings) {

    public LocalDate today() {
        return now.toLocalDate();
    }

    public LocalTime usualHour() {
        return settings.reminderHour();
    }

    public boolean isAfterUsualHour() {
        return !now.toLocalTime().isBefore(usualHour());
    }
}
