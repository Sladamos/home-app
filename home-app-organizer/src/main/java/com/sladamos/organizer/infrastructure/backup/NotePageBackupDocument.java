package com.sladamos.organizer.infrastructure.backup;

import java.time.LocalDate;
import java.util.UUID;

public record NotePageBackupDocument(
        UUID id,
        UUID parentId,
        long position,
        String title,
        boolean pinned,
        LocalDate trashedOn,
        String document,
        long revision) {}
