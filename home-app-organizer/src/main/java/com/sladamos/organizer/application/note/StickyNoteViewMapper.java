package com.sladamos.organizer.application.note;

import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteContent;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class StickyNoteViewMapper {

    public StickyNoteView viewOf(StickyNote stickyNote) {
        StickyNoteContent content = stickyNote.content();
        LocalDate addedOn = stickyNote.state().addedOn();
        return new StickyNoteView(stickyNote.id().value(), content.text(), content.colour(), addedOn);
    }

    public TrashedStickyNoteView trashedViewOf(StickyNote stickyNote) {
        StickyNoteContent content = stickyNote.content();
        LocalDate trashedOn = stickyNote.state().trashedOn().orElseThrow();
        LocalDate purgedOn = stickyNote.purgedOn().orElseThrow();
        return new TrashedStickyNoteView(
                stickyNote.id().value(), content.text(), content.colour(), trashedOn, purgedOn);
    }
}
