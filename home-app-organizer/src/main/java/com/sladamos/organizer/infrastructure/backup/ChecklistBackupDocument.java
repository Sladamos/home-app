package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.checklist.ChecklistKind;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ChecklistBackupDocument(
        UUID id,
        String name,
        ChecklistKind kind,
        List<ChecklistItemDocument> items,
        LocalDate archivedOn,
        LocalDate trashedOn) {

    public record ChecklistItemDocument(UUID id, String text, long position, boolean checked) {}
}
