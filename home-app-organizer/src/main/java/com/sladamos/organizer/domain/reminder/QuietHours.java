package com.sladamos.organizer.domain.reminder;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record QuietHours(boolean on, LocalTime from, LocalTime to) {

    private static final LocalTime EVENING = LocalTime.of(22, 0);
    private static final LocalTime MORNING = LocalTime.of(8, 0);

    public QuietHours {
        if (from == null || to == null) {
            throw new InvalidOrganizerValueException("organizer.validation.quietHours");
        }
        from = from.withSecond(0).withNano(0);
        to = to.withSecond(0).withNano(0);
    }

    public QuietHours() {
        this(true, EVENING, MORNING);
    }

    public boolean cover(LocalTime time) {
        if (!on) {
            return false;
        }
        boolean started = !time.isBefore(from);
        boolean notFinished = time.isBefore(to);
        return from.isAfter(to) ? started || notFinished : started && notFinished;
    }

    public LocalDateTime awakeAt(LocalDateTime time) {
        if (!cover(time.toLocalTime())) {
            return time;
        }
        LocalDate day = time.toLocalDate();
        LocalDate morning = time.toLocalTime().isBefore(to) ? day : day.plusDays(1);
        return morning.atTime(to);
    }
}
