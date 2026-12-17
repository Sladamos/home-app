package com.sladamos.organizer.domain.reminder;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalTime;

public record ReminderSettings(LocalTime reminderHour, boolean desktopNotices) {

    public ReminderSettings {
        if (reminderHour == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminderHour");
        }
        reminderHour = reminderHour.withSecond(0).withNano(0);
    }
}
