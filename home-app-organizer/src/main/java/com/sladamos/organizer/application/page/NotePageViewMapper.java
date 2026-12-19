package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageExcerpt;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageMatch;
import com.sladamos.organizer.domain.page.SearchedWords;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class NotePageViewMapper {

    public NotePageView viewOf(NotePage page) {
        UUID parentId = page.place().parentId().map(NotePageId::value).orElse(null);
        return new NotePageView(
                page.id().value(), parentId, page.title().value(), page.state().pinned());
    }

    public NotePageContentView contentViewOf(NotePage page, NotePageContent content) {
        return new NotePageContentView(
                page.title().value(), content.document().json(), content.revision());
    }

    public FoundNotePageView foundViewOf(NotePageMatch match, SearchedWords words) {
        NotePageExcerpt excerpt = new NotePageExcerpt(match.text(), words);
        return new FoundNotePageView(match.pageId().value(), excerpt.value());
    }

    public TrashedNotePageView trashedViewOf(NotePage page, long subpages) {
        LocalDate trashedOn = page.state().trashedOn().orElseThrow();
        LocalDate purgedOn = page.purgedOn().orElseThrow();
        return new TrashedNotePageView(page.id().value(), page.title().value(), subpages, trashedOn, purgedOn);
    }
}
