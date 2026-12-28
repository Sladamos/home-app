package com.sladamos.sport.domain.swim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.trash.TrashMark;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SwimTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    private final SwimDetails details = new SwimDetails(
            DAY, new SwimPlace(" Basen ", Optional.of(25)), new SwimEffort(1500, 1950), SwimStyle.FRONT_CRAWL, " ");

    @Test
    void trimsTheWordsItKeeps() {
        assertThat(details.place().name()).isEqualTo("Basen");
        assertThat(details.note()).isEmpty();
        assertThat(new SwimPlace(null, null).poolLength()).isEmpty();
    }

    @Test
    void cannotBeChangedWhileInTheTrash() {
        Swim swim = new Swim(new SwimId(UUID.randomUUID()), details, new TrashMark(Optional.empty()));
        Swim trashed = swim.trashed(DAY);

        assertThatThrownBy(() -> trashed.changed(details))
                .isInstanceOf(SportRuleViolationException.class)
                .hasMessage("sport.entry.inTrash");
        assertThat(trashed.restored().changed(details).trash().isInTrash()).isFalse();
    }

    @Test
    void keepsTheLimitsOfTheEffortAndThePool() {
        assertThatThrownBy(() -> new SwimEffort(1, 0)).hasMessage("sport.validation.swimDuration");
        assertThatThrownBy(() -> new SwimEffort(1, 86401)).hasMessage("sport.validation.swimDuration");
        assertThatThrownBy(() -> new SwimPlace("", Optional.of(101))).hasMessage("sport.validation.poolLength");
        assertThat(new SwimEffort(30000, 86400).distance()).isEqualTo(30000);
        assertThat(new SwimPlace("", Optional.of(10)).poolLength()).contains(10);
    }
}
