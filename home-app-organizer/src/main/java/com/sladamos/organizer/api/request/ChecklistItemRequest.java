package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OrganizerChecklistItemRequest")
public record ChecklistItemRequest(String text, Boolean checked, Long position) {}
