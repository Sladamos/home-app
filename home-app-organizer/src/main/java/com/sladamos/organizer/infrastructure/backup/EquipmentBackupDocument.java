package com.sladamos.organizer.infrastructure.backup;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record EquipmentBackupDocument(
        UUID id,
        String name,
        String model,
        String serialNumber,
        String description,
        LocalDate boughtOn,
        String manualLink,
        UUID photoId,
        LocalDate trashedOn,
        List<EntryDocument> entries) {

    public record EntryDocument(UUID id, LocalDate day, String text) {}
}
