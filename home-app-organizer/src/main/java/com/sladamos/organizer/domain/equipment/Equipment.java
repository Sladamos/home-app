package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.time.LocalDate;
import java.util.Optional;

public record Equipment(
        EquipmentId id, EquipmentDetails details, Optional<EquipmentPhotoId> photoId, Optional<LocalDate> trashedOn) {

    private static final int DAYS_IN_TRASH = 30;

    public Equipment(EquipmentId id, EquipmentDetails details) {
        this(id, details, Optional.empty(), Optional.empty());
    }

    public Equipment edited(EquipmentDetails newDetails) {
        requireOutsideTrash();
        return new Equipment(id, newDetails, photoId, trashedOn);
    }

    public Equipment withPhoto(EquipmentPhotoId newPhotoId) {
        requireOutsideTrash();
        return new Equipment(id, details, Optional.of(newPhotoId), trashedOn);
    }

    public Equipment withoutPhoto() {
        requireOutsideTrash();
        return new Equipment(id, details, Optional.empty(), trashedOn);
    }

    public boolean shows(EquipmentPhotoId candidate) {
        return photoId.filter(candidate::equals).isPresent();
    }

    public Optional<ManualLink> manualLink() {
        return details.facts().manualLink();
    }

    public boolean isInTrash() {
        return trashedOn.isPresent();
    }

    public Equipment trashed(LocalDate day) {
        return isInTrash() ? this : new Equipment(id, details, photoId, Optional.of(day));
    }

    public Equipment restored() {
        return new Equipment(id, details, photoId, Optional.empty());
    }

    public Optional<LocalDate> purgedOn() {
        return trashedOn.map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }

    public void requireOutsideTrash() {
        if (isInTrash()) {
            throw new OrganizerRuleViolationException("organizer.equipment.inTrash");
        }
    }
}
