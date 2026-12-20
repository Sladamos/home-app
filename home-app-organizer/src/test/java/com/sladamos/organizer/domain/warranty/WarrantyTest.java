package com.sladamos.organizer.domain.warranty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.ReminderLead;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WarrantyTest {

    private static final LocalDate END = LocalDate.of(2027, 1, 31);
    private static final LocalTime EIGHT = LocalTime.of(8, 0);
    private static final ReminderSettings REMINDERS_AT_EIGHT = new ReminderSettings(EIGHT, true);
    private static final ReminderLead MONTH = new ReminderLead(1, PeriodUnit.MONTH);

    private Warranty warranty(Optional<LocalDate> boughtOn, Optional<ReminderLead> reminder) {
        WarrantyDetails details = new WarrantyDetails(
                new WarrantyName(" Pralka "), new WarrantyPurchase(null, boughtOn), new WarrantyDescription(null));
        return new Warranty(new WarrantyId(UUID.randomUUID()), details, new WarrantyTerm(END, reminder));
    }

    private Warranty remindedAMonthBefore() {
        return warranty(Optional.empty(), Optional.of(MONTH));
    }

    @Test
    void keepsTheNameWithoutSpacesAroundAndMissingTextsAsEmpty() {
        WarrantyDetails details = warranty(Optional.empty(), Optional.empty()).details();

        assertThat(details.name().value()).isEqualTo("Pralka");
        assertThat(details.purchase().shop()).isEmpty();
        assertThat(details.description().value()).isEmpty();
    }

    @Test
    void remindsOnTheLastDayOfAShorterMonth() {
        WarrantyTerm term = new WarrantyTerm(LocalDate.of(2027, 3, 31), Optional.of(MONTH));

        assertThat(term.reminderDay()).contains(LocalDate.of(2027, 2, 28));
    }

    @Test
    void waitsWithTheReminderUntilItsDayAndTheUsualHour() {
        Warranty warranty = remindedAMonthBefore();
        LocalDate day = LocalDate.of(2026, 12, 31);

        assertThat(warranty.waitingReminder(new ReminderMoment(day.minusDays(1).atTime(12, 0), REMINDERS_AT_EIGHT)))
                .isEmpty();
        assertThat(warranty.waitingReminder(new ReminderMoment(day.atTime(7, 59), REMINDERS_AT_EIGHT)))
                .isEmpty();
        assertThat(warranty.waitingReminder(new ReminderMoment(day.atTime(8, 0), REMINDERS_AT_EIGHT)))
                .contains(day.atTime(8, 0));
    }

    @Test
    void stillRemindsOnTheLastDayButNotAfterIt() {
        Warranty warranty = remindedAMonthBefore();

        assertThat(warranty.waitingReminder(new ReminderMoment(END.atTime(9, 0), REMINDERS_AT_EIGHT)))
                .isPresent();
        assertThat(warranty.waitingReminder(new ReminderMoment(END.plusDays(1).atTime(9, 0), REMINDERS_AT_EIGHT)))
                .isEmpty();
    }

    @Test
    void staysQuietWithoutAReminderAndInTheTrash() {
        LocalDateTime lastDay = END.atTime(9, 0);

        assertThat(warranty(Optional.empty(), Optional.empty())
                        .waitingReminder(new ReminderMoment(lastDay, REMINDERS_AT_EIGHT)))
                .isEmpty();
        assertThat(remindedAMonthBefore().trashed(END).waitingReminder(new ReminderMoment(lastDay, REMINDERS_AT_EIGHT)))
                .isEmpty();
    }

    @Test
    void canEndOnTheDayOfThePurchaseButNotBeforeIt() {
        assertThat(warranty(Optional.of(END), Optional.empty()).term().validUntil())
                .isEqualTo(END);
        assertThatThrownBy(() -> warranty(Optional.of(END.plusDays(1)), Optional.empty()))
                .hasMessage("organizer.validation.warrantyDates");
    }

    @Test
    void refusesANameThatIsEmptyOrTooLongAndAMissingEnd() {
        assertThatThrownBy(() -> new WarrantyName("  ")).hasMessage("organizer.validation.warrantyName");
        assertThatThrownBy(() -> new WarrantyName("a".repeat(201))).hasMessage("organizer.validation.warrantyName");
        assertThatThrownBy(() -> new WarrantyTerm(null, Optional.empty()))
                .hasMessage("organizer.validation.validUntil");
    }

    @Test
    void waitsThirtyDaysInTheTrashAndCannotBeEditedThere() {
        Warranty trashed = remindedAMonthBefore().trashed(LocalDate.of(2026, 12, 1));

        assertThat(trashed.trashed(END)).isEqualTo(trashed);
        assertThat(trashed.isDueForPurge(LocalDate.of(2026, 12, 30))).isFalse();
        assertThat(trashed.isDueForPurge(LocalDate.of(2026, 12, 31))).isTrue();
        assertThat(trashed.restored().isInTrash()).isFalse();
        assertThatThrownBy(() -> trashed.edited(trashed.details(), trashed.term()))
                .hasMessage("organizer.warranty.inTrash");
    }
}
