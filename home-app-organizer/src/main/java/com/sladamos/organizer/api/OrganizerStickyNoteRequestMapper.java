package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutStickyNoteOrderRequest;
import com.sladamos.organizer.api.request.PutStickyNoteRequest;
import com.sladamos.organizer.application.note.PutStickyNoteCommand;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.note.StickyNoteContent;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteOrder;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrganizerStickyNoteRequestMapper {

    public PutStickyNoteCommand putStickyNoteCommand(StickyNoteId id, PutStickyNoteRequest request) {
        StickyNoteContent content = new StickyNoteContent(request.text(), request.colour());
        return new PutStickyNoteCommand(id, content);
    }

    public StickyNoteOrder stickyNoteOrder(PutStickyNoteOrderRequest request) {
        if (request.noteIds() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.noteOrder");
        }
        List<StickyNoteId> noteIds =
                request.noteIds().stream().map(StickyNoteId::new).toList();
        return new StickyNoteOrder(noteIds);
    }
}
