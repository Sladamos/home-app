package com.sladamos.organizer.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(requiredProperties = {"createdAt", "tasks"})
public record OrganizerBackupSummaryView(Instant createdAt, int tasks) {}
