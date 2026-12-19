package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public record Warranty(WarrantyId id, WarrantyDetails details, WarrantyTerm term, Optional<LocalDate> trashedOn) {

    private static final int DAYS_IN_TRASH = 30;

    public Warranty(WarrantyId id, WarrantyDetails details, WarrantyTerm term) {
        this(id, details, term, Optional.empty());
    }

    public Warranty {
        boolean endsBeforePurchase = details.purchase()
                .boughtOn()
                .filter(day -> term.validUntil().isBefore(day))
                .isPresent();
        if (endsBeforePurchase) {
            throw new InvalidOrganizerValueException("organizer.validation.warrantyDates");
        }
    }

    public Warranty edited(WarrantyDetails newDetails, WarrantyTerm newTerm) {
        requireOutsideTrash();
        return new Warranty(id, newDetails, newTerm);
    }

    public boolean covers(EquipmentId equipmentId) {
        return details.equipmentId().filter(equipmentId::equals).isPresent();
    }

    public Warranty covering(Optional<EquipmentId> equipmentId) {
        return new Warranty(id, details.of(equipmentId), term, trashedOn);
    }

    public Optional<LocalDateTime> waitingReminder(ReminderMoment moment) {
        LocalDate today = moment.today();
        boolean quiet = isInTrash()
                || today.isAfter(term.validUntil())
                || !moment.isAfterUsualHour();
        if (quiet) {
            return Optional.empty();
        }
        return term.reminderDay().filter(day -> !day.isAfter(today)).map(day -> day.atTime(moment.usualHour()));
    }

    public boolean isInTrash() {
        return trashedOn.isPresent();
    }

    public Warranty trashed(LocalDate day) {
        return isInTrash() ? this : new Warranty(id, details, term, Optional.of(day));
    }

    public Warranty restored() {
        return new Warranty(id, details, term);
    }

    public Optional<LocalDate> purgedOn() {
        return trashedOn.map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }

    public void requireOutsideTrash() {
        if (isInTrash()) {
            throw new OrganizerRuleViolationException("organizer.warranty.inTrash");
        }
    }
}
