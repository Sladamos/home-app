package com.sladamos.organizer.infrastructure.backup;

import java.time.LocalDate;
import java.util.UUID;

public record NoteDrawingBackupDocument(UUID id, LocalDate addedOn) {}
