package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePagePlace;
import com.sladamos.organizer.domain.page.NotePageState;
import com.sladamos.organizer.domain.page.NotePageTitle;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class NotePagePersistenceMapper {

    public NotePage toPage(NotePageJpaEntity entity) {
        Optional<NotePageId> parentId =
                Optional.ofNullable(entity.getParentId()).map(NotePageId::new);
        NotePageState state = new NotePageState(entity.isPinned(), Optional.ofNullable(entity.getTrashedOn()));
        return new NotePage(
                new NotePageId(entity.getId()),
                new NotePageTitle(entity.getTitle()),
                new NotePagePlace(parentId, entity.getPosition()),
                state);
    }

    public void copy(NotePage page, NotePageJpaEntity entity) {
        entity.setTitle(page.title().value());
        entity.setParentId(page.place().parentId().map(NotePageId::value).orElse(null));
        entity.setPosition(page.place().position());
        entity.setPinned(page.state().pinned());
        entity.setTrashedOn(page.state().trashedOn().orElse(null));
    }

    public NotePageContent toContent(NotePageContentJpaEntity entity) {
        NotePageDocument document = new NotePageDocument(entity.getDocument(), entity.getPlainText());
        return new NotePageContent(new NotePageId(entity.getPageId()), document, entity.getRevision());
    }

    public void copy(NotePageContent content, NotePageContentJpaEntity entity) {
        entity.setDocument(content.document().json());
        entity.setPlainText(content.document().text());
        entity.setRevision(content.revision());
    }
}
