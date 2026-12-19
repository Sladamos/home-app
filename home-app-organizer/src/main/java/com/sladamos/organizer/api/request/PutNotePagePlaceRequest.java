package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "PutOrganizerNotePagePlaceRequest")
public record PutNotePagePlaceRequest(
        @Schema(description = "Missing for a page at the top of the tree") UUID parentId,
        @Schema(description = "Missing for the last place") UUID beforeId) {}
