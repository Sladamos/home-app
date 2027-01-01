package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import java.time.LocalDateTime;
import java.util.Optional;

/** When to remind about a task; an important reminder rings on the phone again until it is answered. */
public record TaskReminder(ReminderStart start, ReminderRepeat repeat, boolean important) {

    public TaskReminder {
        if (start == null || repeat == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
    }

    public TaskReminder(ReminderStart start, ReminderRepeat repeat) {
        this(start, repeat, false);
    }

    public TaskReminder(ReminderLead lead, Optional<Integer> repeatEveryDays) {
        this(new ReminderStart(lead), new ReminderRepeat(repeatEveryDays, Optional.empty()));
    }

    public Optional<LocalDateTime> waiting(TaskDue due, ReminderMoment moment) {
        LocalDateTime first = start.before(due, moment.usualHour());
        if (first.isAfter(moment.now())) {
            return Optional.empty();
        }
        LocalDateTime latest = repeat.latest(first, moment);
        boolean missedEarlier = !latest.toLocalDate().equals(moment.today());
        boolean waitsForUsualHour = !countsByTheClock() && missedEarlier && !moment.isAfterUsualHour();
        return latest.isAfter(moment.now()) || waitsForUsualHour ? Optional.empty() : Optional.of(latest);
    }

    private boolean countsByTheClock() {
        return start.needsHourOfTask() || repeat.everyMinutes().isPresent();
    }
}
