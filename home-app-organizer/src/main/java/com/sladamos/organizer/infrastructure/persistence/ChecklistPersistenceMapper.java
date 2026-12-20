package com.sladamos.organizer.infrastructure.persistence;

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
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ChecklistPersistenceMapper {

    public Checklist toChecklist(ChecklistJpaEntity entity, List<ChecklistItemJpaEntity> itemEntities) {
        ChecklistId id = new ChecklistId(entity.getId());
        ChecklistDetails details = new ChecklistDetails(new ChecklistName(entity.getName()), entity.getKind());
        List<ChecklistItem> items = itemEntities.stream().map(this::toItem).toList();
        ChecklistState state = new ChecklistState(
                Optional.ofNullable(entity.getArchivedOn()), Optional.ofNullable(entity.getTrashedOn()));
        return new Checklist(id, details, new ChecklistItems(items), state);
    }

    public void copy(Checklist checklist, ChecklistJpaEntity entity) {
        ChecklistDetails details = checklist.details();
        ChecklistState state = checklist.state();
        entity.setName(details.name().value());
        entity.setKind(details.kind());
        entity.setArchivedOn(state.archivedOn().orElse(null));
        entity.setTrashedOn(state.trashedOn().orElse(null));
    }

    public void copyItem(ChecklistItem item, ChecklistItemJpaEntity entity) {
        ChecklistItemState state = item.state();
        entity.setText(item.text().value());
        entity.setPosition(state.position());
        entity.setChecked(state.checked());
    }

    private ChecklistItem toItem(ChecklistItemJpaEntity entity) {
        ChecklistItemId id = new ChecklistItemId(entity.getId());
        ChecklistItemText text = new ChecklistItemText(entity.getText());
        ChecklistItemState state = new ChecklistItemState(entity.getPosition(), entity.getChecked());
        return new ChecklistItem(id, text, state);
    }
}
