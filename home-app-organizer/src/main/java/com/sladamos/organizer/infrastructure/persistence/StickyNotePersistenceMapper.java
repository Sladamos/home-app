package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteContent;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteState;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StickyNotePersistenceMapper {

    public StickyNote toStickyNote(StickyNoteJpaEntity entity) {
        StickyNoteId id = new StickyNoteId(entity.getId());
        StickyNoteContent content = new StickyNoteContent(entity.getText(), entity.getColour());
        Optional<LocalDate> trashedOn = Optional.ofNullable(entity.getTrashedOn());
        StickyNoteState state = new StickyNoteState(entity.getPosition(), entity.getAddedOn(), trashedOn);
        return new StickyNote(id, content, state);
    }

    public void copy(StickyNote stickyNote, StickyNoteJpaEntity entity) {
        StickyNoteContent content = stickyNote.content();
        StickyNoteState state = stickyNote.state();
        entity.setText(content.text());
        entity.setColour(content.colour());
        entity.setPosition(state.position());
        entity.setAddedOn(state.addedOn());
        entity.setTrashedOn(state.trashedOn().orElse(null));
    }
}
