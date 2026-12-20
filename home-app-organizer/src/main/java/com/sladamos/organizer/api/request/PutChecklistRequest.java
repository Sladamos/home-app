package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.checklist.ChecklistKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "PutOrganizerChecklistRequest")
public record PutChecklistRequest(String name, ChecklistKind kind, UUID copyOf) {}
