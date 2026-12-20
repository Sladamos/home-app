package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;
import java.util.UUID;

@Schema(
        name = "PatchOrganizerChecklistRequest",
        description = "Merge patch: items by their id, null removes one, an unknown id with a text adds one")
public record PatchChecklistRequest(Map<UUID, ChecklistItemRequest> items) {}
