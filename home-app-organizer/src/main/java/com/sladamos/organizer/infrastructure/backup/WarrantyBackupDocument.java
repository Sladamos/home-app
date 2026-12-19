package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.warranty.ProofKind;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record WarrantyBackupDocument(
        UUID id,
        String name,
        String shop,
        String description,
        LocalDate boughtOn,
        LocalDate validUntil,
        ReminderDocument reminder,
        LocalDate trashedOn,
        UUID equipmentId,
        List<ProofDocument> proofs) {

    public record ReminderDocument(int beforeCount, PeriodUnit beforeUnit) {}

    public record ProofDocument(UUID id, String name, ProofKind kind) {}
}
