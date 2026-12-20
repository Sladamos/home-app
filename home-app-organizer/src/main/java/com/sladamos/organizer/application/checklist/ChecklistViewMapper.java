package com.sladamos.organizer.application.checklist;

import com.sladamos.organizer.domain.checklist.Checklist;
import com.sladamos.organizer.domain.checklist.ChecklistDetails;
import com.sladamos.organizer.domain.checklist.ChecklistItem;
import com.sladamos.organizer.domain.checklist.ChecklistItemState;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ChecklistViewMapper {

    public ChecklistView viewOf(Checklist checklist) {
        ChecklistDetails details = checklist.details();
        List<ChecklistItemView> items =
                checklist.items().items().stream().map(this::itemView).toList();
        LocalDate archivedOn = checklist.state().archivedOn().orElse(null);
        return new ChecklistView(
                checklist.id().value(), details.name().value(), details.kind(), items, archivedOn);
    }

    public TrashedChecklistView trashedViewOf(Checklist checklist) {
        String name = checklist.details().name().value();
        int items = checklist.items().items().size();
        LocalDate trashedOn = checklist.state().trashedOn().orElseThrow();
        LocalDate purgedOn = checklist.purgedOn().orElseThrow();
        return new TrashedChecklistView(checklist.id().value(), name, items, trashedOn, purgedOn);
    }

    private ChecklistItemView itemView(ChecklistItem item) {
        ChecklistItemState state = item.state();
        return new ChecklistItemView(item.id().value(), item.text().value(), state.checked(), state.position());
    }
}
