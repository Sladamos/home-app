package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "PutOrganizerNotePageContentRequest",
        requiredProperties = {"title", "document", "revision"})
public record PutNotePageContentRequest(String title, String document, Long revision) {}
