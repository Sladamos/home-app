package com.sladamos.organizer.api;

import com.sladamos.organizer.domain.page.NotePageTarget;
import com.sladamos.organizer.api.request.PutNotePageContentRequest;
import com.sladamos.organizer.api.request.PutNotePagePlaceRequest;
import com.sladamos.organizer.api.request.PutNotePageRequest;
import com.sladamos.organizer.application.page.AddNotePageCommand;
import com.sladamos.organizer.application.page.MoveNotePageCommand;
import com.sladamos.organizer.application.page.WriteNotePageCommand;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageDocumentReader;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageTitle;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class OrganizerNotePageRequestMapper {

    private final NotePageDocumentReader notePageDocumentReader;

    public OrganizerNotePageRequestMapper(NotePageDocumentReader notePageDocumentReader) {
        this.notePageDocumentReader = notePageDocumentReader;
    }

    public AddNotePageCommand addNotePageCommand(NotePageId id, PutNotePageRequest request) {
        NotePageTitle title = new NotePageTitle(request.title());
        return new AddNotePageCommand(id, pageId(request.parentId()), title);
    }

    public WriteNotePageCommand writeNotePageCommand(NotePageId id, PutNotePageContentRequest request) {
        if (request.revision() == null) {
            throw new InvalidOrganizerValueException("organizer.validation.request");
        }
        NotePageTitle title = new NotePageTitle(request.title());
        NotePageDocument document = notePageDocumentReader.read(request.document());
        return new WriteNotePageCommand(id, title, document, request.revision());
    }

    public MoveNotePageCommand moveNotePageCommand(NotePageId id, PutNotePagePlaceRequest request) {
        NotePageTarget target = new NotePageTarget(pageId(request.parentId()), pageId(request.beforeId()));
        return new MoveNotePageCommand(id, target);
    }

    private Optional<NotePageId> pageId(UUID id) {
        return Optional.ofNullable(id).map(NotePageId::new);
    }
}
