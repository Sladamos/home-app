package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutReminderSettingsRequest;
import com.sladamos.organizer.application.reminder.ChangeReminderSettingsCommand;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import org.springframework.stereotype.Component;

@Component
public class OrganizerSettingsRequestMapper {

    public ChangeReminderSettingsCommand changeReminderSettingsCommand(PutReminderSettingsRequest request) {
        boolean desktopNotices = Boolean.TRUE.equals(request.desktopNotices());
        ReminderSettings settings = new ReminderSettings(request.reminderHour(), desktopNotices);
        return new ChangeReminderSettingsCommand(settings);
    }
}
