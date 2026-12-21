package com.sladamos.flat.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(requiredProperties = {"createdAt", "flats", "photos"})
public record FlatBackupSummaryView(Instant createdAt, int flats, int photos) {}
