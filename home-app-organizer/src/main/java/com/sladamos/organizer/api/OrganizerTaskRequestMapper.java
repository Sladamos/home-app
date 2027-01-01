package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.DueRequest;
import com.sladamos.organizer.api.request.PutTaskDueRequest;
import com.sladamos.organizer.api.request.PutTaskRequest;
import com.sladamos.organizer.api.request.RecurrenceRequest;
import com.sladamos.organizer.api.request.ReminderRequest;
import com.sladamos.organizer.application.task.MoveTaskCommand;
import com.sladamos.organizer.application.task.PutTaskCommand;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.task.Interval;
import com.sladamos.organizer.domain.task.MoveScope;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import com.sladamos.organizer.domain.task.ReminderLead;
import com.sladamos.organizer.domain.task.ReminderRepeat;
import com.sladamos.organizer.domain.task.ReminderStart;
import com.sladamos.organizer.domain.task.TaskDescription;
import com.sladamos.organizer.domain.task.TaskDetails;
import com.sladamos.organizer.domain.task.TaskDue;
import com.sladamos.organizer.domain.task.TaskId;
import com.sladamos.organizer.domain.task.TaskRecurrence;
import com.sladamos.organizer.domain.task.TaskReminder;
import com.sladamos.organizer.domain.task.TaskTiming;
import com.sladamos.organizer.domain.task.TaskTitle;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class OrganizerTaskRequestMapper {

    private final OrganizerDueRequestMapper organizerDueRequestMapper;

    public OrganizerTaskRequestMapper(OrganizerDueRequestMapper organizerDueRequestMapper) {
        this.organizerDueRequestMapper = organizerDueRequestMapper;
    }

    public PutTaskCommand putTaskCommand(TaskId id, PutTaskRequest request) {
        TaskDetails details =
                new TaskDetails(new TaskTitle(request.title()), new TaskDescription(request.description()));
        Optional<TaskDue> due = organizerDueRequestMapper.optionalDue(request.due());
        TaskRecurrence recurrence = recurrence(request.recurrence());
        Optional<TaskReminder> reminder =
                Optional.ofNullable(request.reminder()).map(this::reminder);
        TaskTiming timing = new TaskTiming(due, recurrence, reminder);
        return new PutTaskCommand(id, details, timing);
    }

    public MoveTaskCommand moveTaskCommand(TaskId id, PutTaskDueRequest request) {
        DueRequest dueRequest = new DueRequest(request.date(), request.time());
        TaskDue due = organizerDueRequestMapper.due(dueRequest);
        MoveScope scope = Optional.ofNullable(request.scope()).orElse(MoveScope.ONCE);
        return new MoveTaskCommand(id, due, scope);
    }

    private TaskRecurrence recurrence(RecurrenceRequest request) {
        if (request == null || request.kind() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.recurrence");
        }
        if (request.kind() == RecurrenceKind.NONE) {
            return new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        }
        if (request.everyCount() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.interval");
        }
        Interval interval = new Interval(request.everyCount(), request.everyUnit());
        boolean quietAtNight = Boolean.TRUE.equals(request.quietAtNight());
        return new TaskRecurrence(request.kind(), Optional.of(interval), quietAtNight);
    }

    private TaskReminder reminder(ReminderRequest request) {
        if (request.beforeCount() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
        ReminderLead lead = new ReminderLead(request.beforeCount(), request.beforeUnit());
        ReminderStart start = new ReminderStart(lead, Optional.ofNullable(request.beforeMinutes()));
        ReminderRepeat repeat = new ReminderRepeat(
                Optional.ofNullable(request.repeatEveryDays()), Optional.ofNullable(request.repeatEveryMinutes()));
        return new TaskReminder(start, repeat, Boolean.TRUE.equals(request.important()));
    }
}
