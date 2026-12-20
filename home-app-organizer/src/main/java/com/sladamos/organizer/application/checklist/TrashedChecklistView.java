package com.sladamos.organizer.application.checklist;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerTrashedChecklistView",
        requiredProperties = {"id", "name", "items", "trashedOn", "purgedOn"})
public record TrashedChecklistView(UUID id, String name, int items, LocalDate trashedOn, LocalDate purgedOn) {}
