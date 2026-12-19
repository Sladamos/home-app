package com.sladamos.organizer.domain.page;

import java.util.List;
import java.util.Optional;

public interface NotePageRepository {

    NotePageTree tree();

    List<NotePage> all();

    Optional<NotePage> findById(NotePageId id);

    void save(NotePage page);

    void removeWithSubpages(NotePageId id);
}
