package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.sailing.WindDirection;
import java.time.LocalDateTime;
import java.util.UUID;

public record LogbookEntryBackupDocument(
        UUID id, LocalDateTime at, int windForce, WindDirection windDirection, Integer course, String text) {}
