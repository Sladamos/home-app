package com.sladamos.organizer.domain.reminder;

public interface ReminderSettingsRepository {

    ReminderSettings current();

    void save(ReminderSettings settings);
}
