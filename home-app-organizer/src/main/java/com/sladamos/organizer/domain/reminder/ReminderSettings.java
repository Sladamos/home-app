package com.sladamos.organizer.domain.reminder;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalTime;

public record ReminderSettings(LocalTime reminderHour, boolean desktopNotices, QuietHours quietHours) {

    public ReminderSettings {
        if (reminderHour == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminderHour");
        }
        if (quietHours == null) {
            throw new InvalidOrganizerValueException("organizer.validation.quietHours");
        }
        reminderHour = reminderHour.withSecond(0).withNano(0);
    }

    public ReminderSettings(LocalTime reminderHour, boolean desktopNotices) {
        this(reminderHour, desktopNotices, new QuietHours());
    }
}
