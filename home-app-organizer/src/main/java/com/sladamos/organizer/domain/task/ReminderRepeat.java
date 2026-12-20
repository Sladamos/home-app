package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public record ReminderRepeat(Optional<Integer> everyDays, Optional<Integer> everyMinutes) {

    public static final int MAX_DAYS = 365;
    public static final int MIN_MINUTES = 5;
    public static final int MAX_MINUTES = 999 * 60;

    public ReminderRepeat {
        if (everyDays == null || everyMinutes == null) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
        boolean daysOutsideRange =
                everyDays.filter(days -> days < 1 || days > MAX_DAYS).isPresent();
        boolean minutesOutsideRange = everyMinutes
                .filter(minutes -> minutes < MIN_MINUTES || minutes > MAX_MINUTES)
                .isPresent();
        boolean countedTwice = everyDays.isPresent() && everyMinutes.isPresent();
        if (daysOutsideRange || minutesOutsideRange || countedTwice) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
    }

    public LocalDateTime latest(LocalDateTime first, ReminderMoment moment) {
        return everyMinutes
                .map(Duration::ofMinutes)
                .map(step -> latestByTheClock(new ReminderSeries(first, step), moment))
                .orElseGet(() -> latestByDays(first, moment));
    }

    private LocalDateTime latestByTheClock(ReminderSeries series, ReminderMoment moment) {
        if (moment.isQuiet()) {
            return series.first();
        }
        LocalDateTime latest = series.latestUntil(moment.now());
        while (latest.isAfter(series.first()) && moment.isQuietAt(latest)) {
            latest = latest.minus(series.step());
        }
        return latest;
    }

    private LocalDateTime latestByDays(LocalDateTime first, ReminderMoment moment) {
        long daysSinceFirst = ChronoUnit.DAYS.between(first.toLocalDate(), moment.today());
        long daysToLatest =
                everyDays.map(days -> daysSinceFirst - daysSinceFirst % days).orElse(0L);
        return first.plusDays(daysToLatest);
    }
}
