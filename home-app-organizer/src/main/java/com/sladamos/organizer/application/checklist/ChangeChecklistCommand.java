package com.sladamos.organizer.application.checklist;

import com.sladamos.organizer.domain.checklist.ChecklistChanges;
import com.sladamos.organizer.domain.checklist.ChecklistId;

public record ChangeChecklistCommand(ChecklistId id, ChecklistChanges changes) {}
