package com.sladamos.organizer.application.task;

import com.sladamos.organizer.domain.task.DoneMoment;
import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskSchedule;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TaskViewMapper {

    public TaskView viewOf(Task task, DoneMoment now) {
        DueView due = task.timing().due().map(this::dueView).orElse(null);
        RecurrenceView recurrence = recurrenceView(task.timing().recurrence());
        ReminderView reminder = task.timing().reminder().map(this::reminderView).orElse(null);
        LocalDate scheduledOn = task.schedule().map(TaskSchedule::scheduledOn).orElse(null);
        Integer dayOfMonth = task.schedule().map(TaskSchedule::dayOfMonth).orElse(null);
        Optional<TaskDue> nextDue = task.proposedNextDue(now);
        LocalDate nextDate = nextDue.map(TaskDue::date).orElse(null);
        LocalTime nextTime = nextDue.flatMap(TaskDue::time).orElse(null);
        return new TaskView(
                task.id().value(),
                task.details().title().value(),
                task.details().description().value(),
                due,
                recurrence,
                reminder,
                scheduledOn,
                dayOfMonth,
                nextDate,
                nextTime,
                task.finished());
    }

    public TrashedTaskView trashedViewOf(Task task) {
        LocalDate trashedOn = task.trashedOn().orElseThrow();
        LocalDate purgedOn = task.purgedOn().orElseThrow();
        return new TrashedTaskView(task.id().value(), task.details().title().value(), trashedOn, purgedOn);
    }

    public CompletionView viewOf(TaskCompletion completion) {
        DueView due = completion.due().map(this::dueView).orElse(null);
        return new CompletionView(
                completion.id().value(),
                completion.taskId().value(),
                completion.doneOn(),
                completion.time().recordedAt(),
                due,
                completion.isForgotten());
    }

    private DueView dueView(TaskDue due) {
        return new DueView(due.date(), due.time().orElse(null));
    }

    private RecurrenceView recurrenceView(TaskRecurrence recurrence) {
        Optional<Interval> interval = recurrence.interval();
        Integer count = interval.map(Interval::count).orElse(null);
        return new RecurrenceView(
                recurrence.kind(), count, interval.map(Interval::unit).orElse(null), recurrence.quietAtNight());
    }

    private ReminderView reminderView(TaskReminder reminder) {
        return new ReminderView(
                reminder.start().lead().count(),
                reminder.start().lead().unit(),
                reminder.start().minutesBefore().orElse(null),
                reminder.repeat().everyDays().orElse(null),
                reminder.repeat().everyMinutes().orElse(null),
                reminder.important());
    }
}
