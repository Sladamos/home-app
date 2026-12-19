package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteContent;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteState;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StickyNoteBackupDocumentMapper {

    public List<StickyNoteBackupDocument> documents(List<StickyNote> stickyNotes) {
        return stickyNotes.stream().map(this::document).toList();
    }

    public List<StickyNote> stickyNotes(List<StickyNoteBackupDocument> documents) {
        return Optional.ofNullable(documents).orElse(List.of()).stream()
                .map(this::stickyNote)
                .toList();
    }

    private StickyNoteBackupDocument document(StickyNote stickyNote) {
        StickyNoteContent content = stickyNote.content();
        StickyNoteState state = stickyNote.state();
        return new StickyNoteBackupDocument(
                stickyNote.id().value(),
                content.text(),
                content.colour(),
                state.position(),
                state.addedOn(),
                state.trashedOn().orElse(null));
    }

    private StickyNote stickyNote(StickyNoteBackupDocument document) {
        StickyNoteId id = new StickyNoteId(document.id());
        StickyNoteContent content = new StickyNoteContent(document.text(), document.colour());
        Optional<LocalDate> trashedOn = Optional.ofNullable(document.trashedOn());
        StickyNoteState state = new StickyNoteState(document.position(), document.addedOn(), trashedOn);
        return new StickyNote(id, content, state);
    }
}
