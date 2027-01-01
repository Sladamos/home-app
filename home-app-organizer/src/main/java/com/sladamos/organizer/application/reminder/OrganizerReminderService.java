package com.sladamos.organizer.application.reminder;

import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.reminder.ReminderSettingsRepository;
import com.sladamos.organizer.domain.reminder.ShownReminderRepository;
import com.sladamos.organizer.domain.reminder.ShownReminders;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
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
        ReminderMoment moment = currentMoment();
        ShownReminders<TaskId> shown = shownReminderRepository.shown();
        show(moment, task -> shown.waits(task.id(), task.waitingReminder(moment)));
    }

    public void remindAtStart() {
        ReminderMoment moment = currentMoment();
        ShownReminders<TaskId> shown = shownReminderRepository.shown();
        show(
                moment,
                task -> shown.waits(task.id(), task.waitingReminder(moment))
                        || moment.isAfterUsualHour()
                                && task.isOverdue(moment.today())
                                && !shown.shownOn(task.id(), moment.today()));
    }

    private ReminderMoment currentMoment() {
        ReminderSettings settings = reminderSettingsRepository.current();
        LocalDateTime now = LocalDateTime.now(clock);
        return new ReminderMoment(now, settings);
    }

    private void show(ReminderMoment moment, Predicate<Task> chosen) {
        if (!moment.settings().desktopNotices()) {
            return;
        }
        List<Task> remindedTasks =
                taskRepository.active().stream().filter(chosen).toList();
        List<RemindedTask> taskReminders =
                remindedTasks.stream().map(this::remindedTask).toList();
        List<RemindedWarranty> warrantyReminders = warrantyReminderService.waiting(moment);
        WaitingReminders waitingReminders = new WaitingReminders(taskReminders, warrantyReminders);
        if (waitingReminders.count() == 0) {
            return;
        }
        reminderNotices.show(waitingReminders);
        remindedTasks.stream().map(Task::id).forEach(id -> shownReminderRepository.markShown(id, moment.now()));
        warrantyReminderService.markShown(warrantyReminders, moment.now());
    }

    private RemindedTask remindedTask(Task task) {
        return new RemindedTask(
                task.details().title().value(), task.timing().due().orElseThrow());
    }
}
