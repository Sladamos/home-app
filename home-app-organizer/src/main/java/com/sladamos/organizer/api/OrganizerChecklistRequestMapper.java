package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.ChecklistItemRequest;
import com.sladamos.organizer.api.request.PatchChecklistRequest;
import com.sladamos.organizer.api.request.PutChecklistRequest;
import com.sladamos.organizer.application.checklist.ChangeChecklistCommand;
import com.sladamos.organizer.application.checklist.PutChecklistCommand;
import com.sladamos.organizer.domain.checklist.ChecklistChanges;
import com.sladamos.organizer.domain.checklist.ChecklistDetails;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistItemChange;
import com.sladamos.organizer.domain.checklist.ChecklistItemId;
import com.sladamos.organizer.domain.checklist.ChecklistItemText;
import com.sladamos.organizer.domain.checklist.ChecklistName;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class OrganizerChecklistRequestMapper {

    public PutChecklistCommand putChecklistCommand(ChecklistId id, PutChecklistRequest request) {
        ChecklistName name = new ChecklistName(request.name());
        ChecklistDetails details = new ChecklistDetails(name, request.kind());
        Optional<ChecklistId> copiedId = Optional.ofNullable(request.copyOf()).map(ChecklistId::new);
        return new PutChecklistCommand(id, details, copiedId);
    }

    public ChangeChecklistCommand changeChecklistCommand(ChecklistId id, PatchChecklistRequest request) {
        if (request.items() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistItem");
        }
        List<ChecklistItemChange> changes = request.items().entrySet().stream()
                .filter(item -> item.getValue() != null)
                .map(this::itemChange)
                .toList();
        Set<ChecklistItemId> removedIds = request.items().entrySet().stream()
                .filter(item -> item.getValue() == null)
                .map(item -> new ChecklistItemId(item.getKey()))
                .collect(Collectors.toSet());
        return new ChangeChecklistCommand(id, new ChecklistChanges(changes, removedIds));
    }

    private ChecklistItemChange itemChange(Map.Entry<UUID, ChecklistItemRequest> item) {
        ChecklistItemRequest change = item.getValue();
        return new ChecklistItemChange(
                new ChecklistItemId(item.getKey()),
                Optional.ofNullable(change.text()).map(ChecklistItemText::new),
                Optional.ofNullable(change.checked()),
                Optional.ofNullable(change.position()));
    }
}
