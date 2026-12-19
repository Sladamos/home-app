package com.sladamos.organizer.application.backup;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(requiredProperties = {"createdAt", "tasks", "warranties", "stickyNotes"})
public record OrganizerBackupSummaryView(Instant createdAt, int tasks, int warranties, int stickyNotes) {}
