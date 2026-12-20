package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

public record ReminderStart(ReminderLead lead, Optional<Integer> minutesBefore) {

    public static final int MAX_MINUTES = 999 * 60;

    private static final ReminderLead ON_THE_DAY = new ReminderLead(0, PeriodUnit.DAY);

    public ReminderStart {
        if (lead == null || minutesBefore == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
        boolean outsideRange = minutesBefore
                .filter(minutes -> minutes < 1 || minutes > MAX_MINUTES)
                .isPresent();
        boolean countedTwice = minutesBefore.isPresent() && lead.count() > 0;
        if (outsideRange || countedTwice) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
    }

    public ReminderStart(ReminderLead lead) {
        this(lead, Optional.empty());
    }

    public ReminderStart(int minutesBefore) {
        this(ON_THE_DAY, Optional.of(minutesBefore));
    }

    public boolean needsHourOfTask() {
        return minutesBefore.isPresent();
    }

    public LocalDateTime before(TaskDue due, LocalTime usualHour) {
        Optional<LocalTime> hourOfTask = due.time().filter(time -> lead.count() == 0);
        LocalDateTime planned = lead.before(due.date()).atTime(hourOfTask.orElse(usualHour));
        return hourOfTask
                .flatMap(time -> minutesBefore)
                .map(planned::minusMinutes)
                .orElse(planned);
    }
}
