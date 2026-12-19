package com.sladamos.organizer.application.page;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerTrashedNotePageView",
        requiredProperties = {"id", "title", "subpages", "trashedOn", "purgedOn"})
public record TrashedNotePageView(UUID id, String title, long subpages, LocalDate trashedOn, LocalDate purgedOn) {}
