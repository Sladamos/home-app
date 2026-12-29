package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.Interval;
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

    private final TaskReminderPersistenceMapper taskReminderPersistenceMapper;

    public TaskPersistenceMapper(TaskReminderPersistenceMapper taskReminderPersistenceMapper) {
        this.taskReminderPersistenceMapper = taskReminderPersistenceMapper;
    }

    public Task toTask(TaskJpaEntity entity) {
        TaskId id = new TaskId(entity.getId());
        TaskDetails details =
                new TaskDetails(new TaskTitle(entity.getTitle()), new TaskDescription(entity.getDescription()));
        Optional<TaskDue> due = Optional.ofNullable(entity.getDueDate())
                .map(date -> new TaskDue(date, Optional.ofNullable(entity.getDueTime())));
        Optional<Interval> interval =
                Optional.ofNullable(entity.getEveryCount()).map(count -> new Interval(count, entity.getEveryUnit()));
        TaskRecurrence recurrence = new TaskRecurrence(entity.getRecurrence(), interval, entity.isQuietAtNight());
        Optional<TaskReminder> reminder = taskReminderPersistenceMapper.toReminder(entity);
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
        entity.setQuietAtNight(recurrence.quietAtNight());
        Optional<TaskReminder> reminder = task.timing().reminder();
        taskReminderPersistenceMapper.copy(reminder, entity);
        entity.setScheduledOn(task.schedule().map(TaskSchedule::scheduledOn).orElse(null));
        entity.setFixedDay(task.schedule().map(TaskSchedule::dayOfMonth).orElse(null));
        entity.setFinished(task.finished());
        entity.setTrashedOn(task.trashedOn().orElse(null));
    }
}
