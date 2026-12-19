package com.sladamos.organizer.infrastructure.backup;

import java.time.LocalDate;
import java.util.UUID;

public record NotePictureBackupDocument(UUID id, LocalDate addedOn) {}
