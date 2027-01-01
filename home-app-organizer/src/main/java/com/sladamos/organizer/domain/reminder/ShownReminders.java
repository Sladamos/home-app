package com.sladamos.organizer.domain.reminder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

/** When the reminder of each task or warranty was shown last, read at once for a whole round of reminders. */
public record ShownReminders<K>(Map<K, LocalDateTime> shownTimes) {

    public ShownReminders {
        shownTimes = Map.copyOf(shownTimes);
    }

    public Optional<LocalDateTime> shownAt(K id) {
        return Optional.ofNullable(shownTimes.get(id));
    }

    /** Whether the planned reminder still waits, because it was not shown since it was due. */
    public boolean waits(K id, Optional<LocalDateTime> planned) {
        Optional<LocalDateTime> shownAt = shownAt(id);
        return planned.filter(
                        time -> shownAt.filter(shown -> !shown.isBefore(time)).isEmpty())
                .isPresent();
    }

    public boolean shownOn(K id, LocalDate day) {
        return shownAt(id).filter(shown -> shown.toLocalDate().equals(day)).isPresent();
    }
}
