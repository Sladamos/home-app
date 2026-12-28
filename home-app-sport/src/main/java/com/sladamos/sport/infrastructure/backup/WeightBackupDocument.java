package com.sladamos.sport.infrastructure.backup;

import java.time.LocalDate;
import java.util.UUID;

public record WeightBackupDocument(UUID id, LocalDate day, int grams, LocalDate trashedOn) {}
