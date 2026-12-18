package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public record TaskReminder(ReminderLead lead, Optional<Integer> repeatEveryDays) {

    public static final int MAX_REPEAT_DAYS = 365;

    public TaskReminder {
        if (lead == null || repeatEveryDays == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
        boolean repeatOutsideRange = repeatEveryDays
                .filter(days -> days < 1 || days > MAX_REPEAT_DAYS)
                .isPresent();
        if (repeatOutsideRange) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
    }

    public LocalDate firstDay(LocalDate dueDate) {
        return lead.before(dueDate);
    }

    public Optional<LocalDate> latestDay(LocalDate dueDate, LocalDate today) {
        LocalDate first = firstDay(dueDate);
        if (today.isBefore(first)) {
            return Optional.empty();
        }
        long daysSinceFirst = ChronoUnit.DAYS.between(first, today);
        long repeat = repeatEveryDays.orElse(0);
        long daysToLatest = repeat == 0 ? 0 : daysSinceFirst - daysSinceFirst % repeat;
        return Optional.of(first.plusDays(daysToLatest));
    }
}
