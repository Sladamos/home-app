package com.sladamos.organizer.application.task;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerTrashedTaskView",
        requiredProperties = {"id", "title", "trashedOn", "purgedOn"})
public record TrashedTaskView(UUID id, String title, LocalDate trashedOn, LocalDate purgedOn) {}
