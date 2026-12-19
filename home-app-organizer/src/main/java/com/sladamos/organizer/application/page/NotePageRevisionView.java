package com.sladamos.organizer.application.page;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "OrganizerNotePageRevisionView",
        requiredProperties = {"revision"})
public record NotePageRevisionView(long revision) {}
