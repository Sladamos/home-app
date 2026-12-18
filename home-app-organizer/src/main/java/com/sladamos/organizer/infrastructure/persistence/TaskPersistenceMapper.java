package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.Task;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskSchedule;
import com.sladamos.organizer.domain.task.TaskState;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TaskPersistenceMapper {

    public Task toTask(TaskJpaEntity entity) {
        TaskId id = new TaskId(entity.getId());
        TaskDetails details =
                new TaskDetails(new TaskTitle(entity.getTitle()), new TaskDescription(entity.getDescription()));
        Optional<TaskDue> due = Optional.ofNullable(entity.getDueDate())
                .map(date -> new TaskDue(date, Optional.ofNullable(entity.getDueTime())));
        Optional<Interval> interval =
                Optional.ofNullable(entity.getEveryCount()).map(count -> new Interval(count, entity.getEveryUnit()));
        TaskRecurrence recurrence = new TaskRecurrence(entity.getRecurrence(), interval);
        Optional<TaskReminder> reminder = Optional.ofNullable(entity.getRemindBeforeCount())
                .map(count -> new TaskReminder(
                        new ReminderLead(count, entity.getRemindBeforeUnit()),
                        Optional.ofNullable(entity.getRemindEveryDays())));
        Optional<TaskSchedule> schedule = Optional.ofNullable(entity.getScheduledOn())
                .map(scheduledOn -> new TaskSchedule(scheduledOn, entity.getFixedDay()));
        TaskTiming timing = new TaskTiming(due, recurrence, reminder);
        TaskState state = new TaskState(schedule, entity.isFinished(), Optional.ofNullable(entity.getTrashedOn()));
        return new Task(id, details, timing, state);
    }

    public void copy(Task task, TaskJpaEntity entity) {
        entity.setTitle(task.details().title().value());
        entity.setDescription(task.details().description().value());
        Optional<TaskDue> due = task.timing().due();
        entity.setDueDate(due.map(TaskDue::date).orElse(null));
        entity.setDueTime(due.flatMap(TaskDue::time).orElse(null));
        TaskRecurrence recurrence = task.timing().recurrence();
        entity.setRecurrence(recurrence.kind());
        entity.setEveryCount(recurrence.interval().map(Interval::count).orElse(null));
        entity.setEveryUnit(recurrence.interval().map(Interval::unit).orElse(null));
        Optional<TaskReminder> reminder = task.timing().reminder();
        entity.setRemindBeforeCount(reminder.map(known -> known.lead().count()).orElse(null));
        entity.setRemindBeforeUnit(reminder.map(known -> known.lead().unit()).orElse(null));
        entity.setRemindEveryDays(
                reminder.flatMap(TaskReminder::repeatEveryDays).orElse(null));
        entity.setScheduledOn(task.schedule().map(TaskSchedule::scheduledOn).orElse(null));
        entity.setFixedDay(task.schedule().map(TaskSchedule::dayOfMonth).orElse(null));
        entity.setFinished(task.finished());
        entity.setTrashedOn(task.trashedOn().orElse(null));
    }
}
