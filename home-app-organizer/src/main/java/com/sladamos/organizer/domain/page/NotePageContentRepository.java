package com.sladamos.organizer.domain.page;

import java.util.List;

public interface NotePageContentRepository {

    List<NotePageContent> all();

    NotePageContent get(NotePageId pageId);

    NotePageContent getToChange(NotePageId pageId);

    List<NotePageMatch> matching(String words);

    void save(NotePageContent content);
}
