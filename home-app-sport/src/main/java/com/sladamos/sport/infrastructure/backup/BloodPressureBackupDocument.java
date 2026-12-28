package com.sladamos.sport.infrastructure.backup;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record BloodPressureBackupDocument(
        UUID id, LocalDateTime measuredAt, int systolic, int diastolic, Integer pulse, LocalDate trashedOn) {}
