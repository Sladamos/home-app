package com.sladamos.organizer.application.task;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerCompletionView",
        requiredProperties = {"id", "taskId", "doneOn", "recordedAt", "forgotten"})
public record CompletionView(
        UUID id, UUID taskId, LocalDate doneOn, Instant recordedAt, DueView due, boolean forgotten) {}
