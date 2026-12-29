package com.sladamos.organizer.domain.reminder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class QuietHoursTest {

    private static final LocalTime TEN_IN_THE_EVENING = LocalTime.of(22, 0);
    private static final LocalTime EIGHT = LocalTime.of(8, 0);

    @Test
    void lastFromTheEveningToTheMorningAtFirst() {
        assertThat(new QuietHours()).isEqualTo(new QuietHours(true, TEN_IN_THE_EVENING, EIGHT));
    }

    @Test
    void coverTheNightAcrossMidnight() {
        QuietHours night = new QuietHours(true, TEN_IN_THE_EVENING, EIGHT);

        assertThat(night.cover(LocalTime.of(21, 59))).isFalse();
        assertThat(night.cover(TEN_IN_THE_EVENING)).isTrue();
        assertThat(night.cover(LocalTime.MIDNIGHT)).isTrue();
        assertThat(night.cover(LocalTime.of(7, 59))).isTrue();
        assertThat(night.cover(EIGHT)).isFalse();
    }

    @Test
    void coverAPartOfOneDay() {
        QuietHours noon = new QuietHours(true, LocalTime.of(12, 0), LocalTime.of(14, 0));

        assertThat(noon.cover(LocalTime.of(11, 59))).isFalse();
        assertThat(noon.cover(LocalTime.of(13, 0))).isTrue();
        assertThat(noon.cover(LocalTime.of(14, 0))).isFalse();
    }

    @Test
    void coverNothingWhenSwitchedOffOrEmpty() {
        assertThat(new QuietHours(false, TEN_IN_THE_EVENING, EIGHT).cover(LocalTime.MIDNIGHT))
                .isFalse();
        assertThat(new QuietHours(true, EIGHT, EIGHT).cover(EIGHT)).isFalse();
    }

    @Test
    void needBothEnds() {
        assertThatThrownBy(() -> new QuietHours(true, null, EIGHT)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new QuietHours(true, EIGHT, null)).isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void wakeAtTheEndOfTheNight() {
        QuietHours night = new QuietHours(true, TEN_IN_THE_EVENING, EIGHT);
        LocalDate day = LocalDate.of(2026, 12, 29);

        assertThat(night.awakeAt(day.atTime(23, 0))).isEqualTo(day.plusDays(1).atTime(EIGHT));
        assertThat(night.awakeAt(day.atTime(2, 0))).isEqualTo(day.atTime(EIGHT));
        assertThat(night.awakeAt(day.atTime(TEN_IN_THE_EVENING)))
                .isEqualTo(day.plusDays(1).atTime(EIGHT));
        assertThat(night.awakeAt(day.atTime(21, 59))).isEqualTo(day.atTime(21, 59));
        assertThat(night.awakeAt(day.atTime(EIGHT))).isEqualTo(day.atTime(EIGHT));
    }

    @Test
    void wakeTheSameDayFromANightAfterMidnight() {
        QuietHours night = new QuietHours(true, LocalTime.of(1, 0), LocalTime.of(6, 0));
        LocalDateTime atThree = LocalDate.of(2026, 12, 29).atTime(3, 0);

        assertThat(night.awakeAt(atThree)).isEqualTo(LocalDate.of(2026, 12, 29).atTime(6, 0));
    }

    @Test
    void leaveEveryTimeAloneWhenOff() {
        QuietHours off = new QuietHours(false, TEN_IN_THE_EVENING, EIGHT);
        LocalDateTime lateEvening = LocalDate.of(2026, 12, 29).atTime(23, 0);

        assertThat(off.awakeAt(lateEvening)).isEqualTo(lateEvening);
    }
}
