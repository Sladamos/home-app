package com.sladamos.organizer.application.checklist;

import com.sladamos.organizer.domain.checklist.ChecklistKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "OrganizerChecklistView",
        requiredProperties = {"id", "name", "kind", "items"})
public record ChecklistView(
        UUID id, String name, ChecklistKind kind, List<ChecklistItemView> items, LocalDate archivedOn) {}
