package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import org.springframework.stereotype.Repository;

@Repository
public class JpaReminderSettingsRepository implements ReminderSettingsRepository {

    private final ReminderSettingJpaEntityRepository reminderSettingJpaEntityRepository;

    public JpaReminderSettingsRepository(ReminderSettingJpaEntityRepository reminderSettingJpaEntityRepository) {
        this.reminderSettingJpaEntityRepository = reminderSettingJpaEntityRepository;
    }

    @Override
    public ReminderSettings current() {
        ReminderSettingJpaEntity entity = onlyRow();
        QuietHours quietHours = new QuietHours(entity.isQuiet(), entity.getQuietFrom(), entity.getQuietTo());
        return new ReminderSettings(entity.getReminderHour(), entity.isDesktopNotices(), quietHours);
    }

    @Override
    public void save(ReminderSettings settings) {
        ReminderSettingJpaEntity entity = onlyRow();
        entity.setReminderHour(settings.reminderHour());
        entity.setDesktopNotices(settings.desktopNotices());
        QuietHours quietHours = settings.quietHours();
        entity.setQuiet(quietHours.on());
        entity.setQuietFrom(quietHours.from());
        entity.setQuietTo(quietHours.to());
        reminderSettingJpaEntityRepository.save(entity);
    }

    private ReminderSettingJpaEntity onlyRow() {
        return reminderSettingJpaEntityRepository
                .findById(ReminderSettingJpaEntity.ONLY_ROW)
                .orElseThrow(() -> new IllegalStateException("The reminder settings row is missing"));
    }
}
