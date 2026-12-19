package com.sladamos.organizer.application.page;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "OrganizerFoundNotePageView",
        requiredProperties = {"id", "excerpt"})
public record FoundNotePageView(UUID id, String excerpt) {}
