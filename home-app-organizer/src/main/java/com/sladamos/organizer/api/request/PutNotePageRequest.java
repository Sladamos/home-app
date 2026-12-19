package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "PutOrganizerNotePageRequest")
public record PutNotePageRequest(UUID parentId, String title) {}
