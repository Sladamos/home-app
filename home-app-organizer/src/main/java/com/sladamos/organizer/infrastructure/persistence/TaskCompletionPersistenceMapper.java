package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.CompletionId;
import com.sladamos.organizer.domain.task.CompletionTime;
import com.sladamos.organizer.domain.task.TaskCompletion;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskPlace;
import com.sladamos.organizer.domain.task.TaskSchedule;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TaskCompletionPersistenceMapper {

    public TaskCompletion toCompletion(TaskCompletionJpaEntity entity) {
        CompletionTime time = new CompletionTime(entity.getDoneOn(), entity.getRecordedAt());
        Optional<TaskDue> due = Optional.ofNullable(entity.getDueDate())
                .map(date -> new TaskDue(date, Optional.ofNullable(entity.getDueTime())));
        Optional<TaskSchedule> schedule = Optional.ofNullable(entity.getScheduledOn())
                .map(scheduledOn -> new TaskSchedule(scheduledOn, entity.getFixedDay()));
        TaskPlace place = new TaskPlace(due, schedule);
        return new TaskCompletion(
                new CompletionId(entity.getId()),
                new TaskId(entity.getTaskId()),
                time,
                place,
                Optional.ofNullable(entity.getForgottenOn()));
    }

    public TaskCompletionJpaEntity toEntity(TaskCompletion completion) {
        TaskCompletionJpaEntity entity = new TaskCompletionJpaEntity(
                completion.id().value(), completion.taskId().value());
        entity.setDoneOn(completion.doneOn());
        entity.setRecordedAt(completion.time().recordedAt());
        Optional<TaskDue> due = completion.due();
        entity.setDueDate(due.map(TaskDue::date).orElse(null));
        entity.setDueTime(due.flatMap(TaskDue::time).orElse(null));
        Optional<TaskSchedule> schedule = completion.place().schedule();
        entity.setScheduledOn(schedule.map(TaskSchedule::scheduledOn).orElse(null));
        entity.setFixedDay(schedule.map(TaskSchedule::dayOfMonth).orElse(null));
        entity.setForgottenOn(completion.forgottenOn().orElse(null));
        return entity;
    }
}
