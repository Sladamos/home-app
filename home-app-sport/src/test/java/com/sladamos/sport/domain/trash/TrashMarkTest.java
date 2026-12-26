package com.sladamos.sport.domain.trash;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TrashMarkTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @Test
    void anEntryOutsideTheTrashIsNeverPurged() {
        TrashMark mark = new TrashMark(Optional.empty());

        assertThat(mark.isInTrash()).isFalse();
        assertThat(mark.purgedOn()).isEmpty();
        assertThat(mark.isDueForPurge(DAY.plusYears(5))).isFalse();
    }

    @Test
    void waitsThirtyDaysFromTheDayItWasTrashed() {
        TrashMark mark = new TrashMark(Optional.empty()).trashed(DAY);

        assertThat(mark.isInTrash()).isTrue();
        assertThat(mark.purgedOn()).contains(DAY.plusDays(30));
        assertThat(mark.isDueForPurge(DAY.plusDays(29))).isFalse();
        assertThat(mark.isDueForPurge(DAY.plusDays(30))).isTrue();
    }

    @Test
    void trashingAgainKeepsTheFirstDayAndRestoringClearsIt() {
        TrashMark mark = new TrashMark(Optional.empty()).trashed(DAY).trashed(DAY.plusDays(10));

        assertThat(mark.trashedOn()).contains(DAY);
        assertThat(mark.restored().isInTrash()).isFalse();
    }
}
