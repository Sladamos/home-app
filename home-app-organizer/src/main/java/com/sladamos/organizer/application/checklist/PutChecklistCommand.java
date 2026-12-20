package com.sladamos.organizer.application.checklist;

import com.sladamos.organizer.domain.checklist.ChecklistDetails;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import java.util.Optional;

public record PutChecklistCommand(ChecklistId id, ChecklistDetails details, Optional<ChecklistId> copiedId) {}
