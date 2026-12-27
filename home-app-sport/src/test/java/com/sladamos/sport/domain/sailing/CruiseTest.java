package com.sladamos.sport.domain.sailing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CruiseTest {

    private static final LocalDate START = LocalDate.of(2026, 7, 4);

    @Test
    void countsTheDaysOfACruiseWithBothEnds() {
        assertThat(new CruisePeriod(START, START).days()).isEqualTo(1);
        assertThat(new CruisePeriod(START, START.plusDays(13)).days()).isEqualTo(14);
    }

    @Test
    void refusesACruiseEndingBeforeItStartsOrLongerThanAYear() {
        assertThatThrownBy(() -> new CruisePeriod(START, START.minusDays(1)))
                .isInstanceOf(InvalidSportValueException.class)
                .hasMessage("sport.validation.cruisePeriod");
        assertThatThrownBy(() -> new CruisePeriod(START, START.plusDays(366)))
                .hasMessage("sport.validation.cruisePeriod");
        assertThatThrownBy(() -> new CruisePeriod(null, START)).hasMessage("sport.validation.cruisePeriod");
    }

    @Test
    void keepsNightHoursWithinAllHours() {
        assertThat(new SailingHours(Optional.of(60), Optional.of(60)).atNight()).contains(60);
        assertThat(new SailingHours(Optional.empty(), Optional.empty()).total()).isEmpty();
        assertThatThrownBy(() -> new SailingHours(Optional.of(10), Optional.of(11)))
                .hasMessage("sport.validation.cruiseNightHours");
        assertThatThrownBy(() -> new SailingHours(Optional.empty(), Optional.of(1)))
                .hasMessage("sport.validation.cruiseNightHours");
        assertThatThrownBy(() -> new SailingHours(Optional.of(-1), Optional.empty()))
                .hasMessage("sport.validation.cruiseHours");
    }

    @Test
    void needsANameAndAPlaceOnEarthForEveryPoint() {
        assertThatThrownBy(() -> details("  ", List.of())).hasMessage("sport.validation.cruiseName");
        assertThatThrownBy(() -> new Waypoint(91, 10, "")).hasMessage("sport.validation.waypoint");
        assertThatThrownBy(() -> new Waypoint(54, Double.NaN, "")).hasMessage("sport.validation.waypoint");
        assertThatThrownBy(() -> new Waypoint(54, 18, "x".repeat(61))).hasMessage("sport.validation.waypointName");
        assertThat(new Waypoint(54, 18, "  Hel  ").name()).isEqualTo("Hel");
    }

    @Test
    void needsWindUpTo9AndACourseWithinACircleAndAText() {
        LocalDateTime at = START.atTime(8, 0);
        Wind wind = new Wind(4, WindDirection.W);

        assertThatThrownBy(() -> new Wind(10, WindDirection.W)).hasMessage("sport.validation.wind");
        assertThatThrownBy(() -> new Wind(-1, WindDirection.W)).hasMessage("sport.validation.wind");
        assertThatThrownBy(() -> new Wind(3, null)).hasMessage("sport.validation.wind");
        assertThatThrownBy(() -> new LogbookNote(at, wind, Optional.of(360), "Wyjście"))
                .hasMessage("sport.validation.course");
        assertThatThrownBy(() -> new LogbookNote(at, wind, Optional.empty(), " "))
                .hasMessage("sport.validation.logbookText");
        assertThat(new LogbookNote(at, wind, Optional.of(0), "Wyjście").course())
                .contains(0);
    }

    @Test
    void keepsTheLogbookInTimeOrderAndReplacesAnEntryWithTheSameId() {
        Cruise cruise = cruise();
        LogbookEntryId first = new LogbookEntryId(UUID.randomUUID());
        LogbookEntryId second = new LogbookEntryId(UUID.randomUUID());

        Cruise written = cruise.withEntry(entry(second, 12, "Hel"))
                .withEntry(entry(first, 8, "Wyjście"))
                .withEntry(entry(second, 13, "Hel, zacumowani"));

        assertThat(written.logbook())
                .extracting(entry -> entry.note().text())
                .containsExactly("Wyjście", "Hel, zacumowani");
        assertThat(written.withoutEntry(first).logbook()).hasSize(1);
        assertThatThrownBy(() -> written.withoutEntry(new LogbookEntryId(UUID.randomUUID())))
                .isInstanceOf(SportNotFoundException.class);
    }

    @Test
    void cannotBeChangedInTheTrash() {
        Cruise trashed = cruise().trashed(START);

        assertThatThrownBy(() -> trashed.withEntry(entry(new LogbookEntryId(UUID.randomUUID()), 8, "Wyjście")))
                .isInstanceOf(SportRuleViolationException.class);
        assertThat(trashed.restored()
                        .withEntry(entry(new LogbookEntryId(UUID.randomUUID()), 8, "Wyjście"))
                        .logbook())
                .hasSize(1);
    }

    private Cruise cruise() {
        return new Cruise(
                new CruiseId(UUID.randomUUID()),
                details("Bałtyk", List.of(new Waypoint(54.52, 18.55, "Gdynia"))),
                List.of(),
                new TrashMark(Optional.empty()));
    }

    private CruiseDetails details(String name, List<Waypoint> waypoints) {
        return new CruiseDetails(
                name,
                new CruisePeriod(START, START.plusDays(6)),
                new CruiseBoard("Zawisza", CrewRole.CREW, "", ""),
                new SailingHours(Optional.empty(), Optional.empty()),
                waypoints);
    }

    private LogbookEntry entry(LogbookEntryId id, int hour, String text) {
        LogbookNote note = new LogbookNote(START.atTime(hour, 0), new Wind(4, WindDirection.W), Optional.empty(), text);
        return new LogbookEntry(id, note);
    }
}
