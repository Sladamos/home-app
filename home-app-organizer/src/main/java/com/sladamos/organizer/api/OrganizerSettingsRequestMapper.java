package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.QuietHoursRequest;
import com.sladamos.organizer.domain.reminder.QuietHours;
import java.util.Optional;
import com.sladamos.organizer.api.request.PutReminderSettingsRequest;
import com.sladamos.organizer.application.reminder.ChangeReminderSettingsCommand;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import org.springframework.stereotype.Component;

@Component
public class OrganizerSettingsRequestMapper {

    public ChangeReminderSettingsCommand changeReminderSettingsCommand(PutReminderSettingsRequest request) {
        boolean desktopNotices = Boolean.TRUE.equals(request.desktopNotices());
        QuietHours quietHours = Optional.ofNullable(request.quietHours())
                .map(this::quietHours)
                .orElse(null);
        ReminderSettings settings = new ReminderSettings(request.reminderHour(), desktopNotices, quietHours);
        return new ChangeReminderSettingsCommand(settings);
    }

    private QuietHours quietHours(QuietHoursRequest request) {
        boolean on = Boolean.TRUE.equals(request.on());
        return new QuietHours(on, request.from(), request.to());
    }
}
