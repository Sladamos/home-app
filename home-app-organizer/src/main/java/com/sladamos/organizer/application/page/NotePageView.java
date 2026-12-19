package com.sladamos.organizer.application.page;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "OrganizerNotePageView",
        requiredProperties = {"id", "title", "pinned"})
public record NotePageView(UUID id, UUID parentId, String title, boolean pinned) {}
