package com.sladamos.organizer.application.page;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "OrganizerNotePageContentView",
        requiredProperties = {"title", "document", "revision"})
public record NotePageContentView(
        String title,
        @Schema(description = "The document of the editor written as JSON") String document,
        @Schema(description = "Send it back with the next change") long revision) {}
