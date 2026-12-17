package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerReminderService {

    private final TaskRepository taskRepository;
    private final ShownReminderRepository shownReminderRepository;
    private final ReminderSettingsRepository reminderSettingsRepository;
    private final ReminderNotices reminderNotices;
    private final Clock clock;

    public OrganizerReminderService(
            TaskRepository taskRepository,
            ShownReminderRepository shownReminderRepository,
            ReminderSettingsRepository reminderSettingsRepository,
            ReminderNotices reminderNotices,
            @Qualifier("organizerClock") Clock clock) {
        this.taskRepository = taskRepository;
        this.shownReminderRepository = shownReminderRepository;
        this.reminderSettingsRepository = reminderSettingsRepository;
        this.reminderNotices = reminderNotices;
        this.clock = clock;
    }

    public void remindNow() {
        ReminderSettings settings = reminderSettingsRepository.current();
        LocalDateTime now = LocalDateTime.now(clock);
        if (!settings.desktopNotices() || now.toLocalTime().isBefore(settings.reminderHour())) {
            return;
        }
        LocalDate today = now.toLocalDate();
        List<Task> remindedTasks = taskRepository.all().stream()
                .filter(task -> waitsForReminder(task, today))
                .toList();
        if (remindedTasks.isEmpty()) {
            return;
        }
        List<RemindedTask> reminders = remindedTasks.stream().map(this::remindedTask).toList();
        reminderNotices.show(reminders);
        remindedTasks.forEach(task -> shownReminderRepository.markShown(task.id(), today));
    }

    private boolean waitsForReminder(Task task, LocalDate today) {
        Optional<LocalDate> reminderDay = task.reminderDay(today);
        Optional<LocalDate> shownOn = shownReminderRepository.shownOn(task.id());
        return reminderDay.filter(day -> shownOn.filter(shown -> !shown.isBefore(day)).isEmpty())
                .isPresent();
    }

    private RemindedTask remindedTask(Task task) {
        return new RemindedTask(task.details().title().value(), task.timing().due().orElseThrow());
    }
}
