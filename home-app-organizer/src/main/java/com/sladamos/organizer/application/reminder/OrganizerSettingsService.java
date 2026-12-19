package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerSettingsService {

    private final ReminderSettingsRepository reminderSettingsRepository;

    public OrganizerSettingsService(ReminderSettingsRepository reminderSettingsRepository) {
        this.reminderSettingsRepository = reminderSettingsRepository;
    }

    @Transactional(readOnly = true)
    public ReminderSettingsView current() {
        ReminderSettings settings = reminderSettingsRepository.current();
        QuietHours quietHours = settings.quietHours();
        QuietHoursView quietHoursView = new QuietHoursView(quietHours.on(), quietHours.from(), quietHours.to());
        return new ReminderSettingsView(settings.reminderHour(), settings.desktopNotices(), quietHoursView);
    }

    public void change(ChangeReminderSettingsCommand command) {
        reminderSettingsRepository.save(command.settings());
    }
}
