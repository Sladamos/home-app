package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistDetails;
import com.sladamos.organizer.domain.checklist.ChecklistId;
import com.sladamos.organizer.domain.checklist.ChecklistItem;
import com.sladamos.organizer.domain.checklist.ChecklistItemId;
import com.sladamos.organizer.domain.checklist.ChecklistItemState;
import com.sladamos.organizer.domain.checklist.ChecklistItemText;
import com.sladamos.organizer.domain.checklist.ChecklistItems;
import com.sladamos.organizer.domain.checklist.ChecklistName;
import com.sladamos.organizer.domain.checklist.ChecklistState;
import com.sladamos.organizer.infrastructure.backup.ChecklistBackupDocument.ChecklistItemDocument;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ChecklistBackupDocumentMapper {

    public List<ChecklistBackupDocument> documents(List<Checklist> checklists) {
        return checklists.stream().map(this::document).toList();
    }

    public List<Checklist> checklists(List<ChecklistBackupDocument> documents) {
        return Optional.ofNullable(documents).orElse(List.of()).stream()
                .map(this::checklist)
                .toList();
    }

    private ChecklistBackupDocument document(Checklist checklist) {
        ChecklistDetails details = checklist.details();
        ChecklistState state = checklist.state();
        List<ChecklistItemDocument> items =
                checklist.items().items().stream().map(this::itemDocument).toList();
        return new ChecklistBackupDocument(
                checklist.id().value(),
                details.name().value(),
                details.kind(),
                items,
                state.archivedOn().orElse(null),
                state.trashedOn().orElse(null));
    }

    private ChecklistItemDocument itemDocument(ChecklistItem item) {
        ChecklistItemState state = item.state();
        return new ChecklistItemDocument(item.id().value(), item.text().value(), state.position(), state.checked());
    }

    private Checklist checklist(ChecklistBackupDocument document) {
        ChecklistId id = new ChecklistId(document.id());
        ChecklistDetails details = new ChecklistDetails(new ChecklistName(document.name()), document.kind());
        List<ChecklistItem> items = Optional.ofNullable(document.items()).orElse(List.of()).stream()
                .map(this::item)
                .toList();
        ChecklistState state = new ChecklistState(
                Optional.ofNullable(document.archivedOn()), Optional.ofNullable(document.trashedOn()));
        return new Checklist(id, details, new ChecklistItems(items), state);
    }

    private ChecklistItem item(ChecklistItemDocument document) {
        ChecklistItemId id = new ChecklistItemId(document.id());
        ChecklistItemText text = new ChecklistItemText(document.text());
        ChecklistItemState state = new ChecklistItemState(document.position(), document.checked());
        return new ChecklistItem(id, text, state);
    }
}
