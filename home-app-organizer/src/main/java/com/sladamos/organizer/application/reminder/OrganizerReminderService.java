package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerReminderService {

    private final TaskRepository taskRepository;
    private final ShownReminderRepository shownReminderRepository;
    private final WarrantyReminderService warrantyReminderService;
    private final ReminderSettingsRepository reminderSettingsRepository;
    private final ReminderNotices reminderNotices;
    private final Clock clock;

    public OrganizerReminderService(
            TaskRepository taskRepository,
            ShownReminderRepository shownReminderRepository,
            WarrantyReminderService warrantyReminderService,
            ReminderSettingsRepository reminderSettingsRepository,
            ReminderNotices reminderNotices,
            @Qualifier("organizerClock") Clock clock) {
        this.taskRepository = taskRepository;
        this.shownReminderRepository = shownReminderRepository;
        this.warrantyReminderService = warrantyReminderService;
        this.reminderSettingsRepository = reminderSettingsRepository;
        this.reminderNotices = reminderNotices;
        this.clock = clock;
    }

    public void remindNow() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalTime usualHour = reminderSettingsRepository.current().reminderHour();
        show(now, task -> waitsForReminder(task, now, usualHour));
    }

    public void remindAtStart() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalTime usualHour = reminderSettingsRepository.current().reminderHour();
        boolean afterUsualHour = !now.toLocalTime().isBefore(usualHour);
        show(
                now,
                task -> waitsForReminder(task, now, usualHour)
                        || afterUsualHour && isOverdueAndNotShownToday(task, now.toLocalDate()));
    }

    private void show(LocalDateTime now, Predicate<Task> chosen) {
        ReminderSettings settings = reminderSettingsRepository.current();
        if (!settings.desktopNotices()) {
            return;
        }
        List<Task> remindedTasks =
                taskRepository.active().stream().filter(chosen).toList();
        List<RemindedTask> taskReminders =
                remindedTasks.stream().map(this::remindedTask).toList();
        List<RemindedWarranty> warrantyReminders = warrantyReminderService.waiting(now, settings.reminderHour());
        WaitingReminders waitingReminders = new WaitingReminders(taskReminders, warrantyReminders);
        if (waitingReminders.count() == 0) {
            return;
        }
        reminderNotices.show(waitingReminders);
        remindedTasks.forEach(task -> shownReminderRepository.markShown(task.id(), now));
        warrantyReminderService.markShown(warrantyReminders, now);
    }

    private boolean waitsForReminder(Task task, LocalDateTime now, LocalTime usualHour) {
        Optional<LocalDateTime> planned = task.waitingReminder(now, usualHour);
        Optional<LocalDateTime> shownAt = shownReminderRepository.shownAt(task.id());
        return planned.filter(
                        time -> shownAt.filter(shown -> !shown.isBefore(time)).isEmpty())
                .isPresent();
    }

    private boolean isOverdueAndNotShownToday(Task task, LocalDate today) {
        Optional<LocalDateTime> shownAt = shownReminderRepository.shownAt(task.id());
        boolean shownToday =
                shownAt.filter(shown -> shown.toLocalDate().equals(today)).isPresent();
        return task.isOverdue(today) && !shownToday;
    }

    private RemindedTask remindedTask(Task task) {
        return new RemindedTask(
                task.details().title().value(), task.timing().due().orElseThrow());
    }
}
