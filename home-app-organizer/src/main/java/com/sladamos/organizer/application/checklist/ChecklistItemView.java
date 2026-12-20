package com.sladamos.organizer.application.checklist;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "OrganizerChecklistItemView",
        requiredProperties = {"id", "text", "checked", "position"})
public record ChecklistItemView(UUID id, String text, boolean checked, long position) {}
