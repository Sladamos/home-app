package com.sladamos.organizer.domain.note;

import java.util.List;
import java.util.Optional;

public interface StickyNoteRepository {

    List<StickyNote> all();

    List<StickyNote> active();

    List<StickyNote> trashed();

    Optional<StickyNote> findById(StickyNoteId id);

    StickyNote get(StickyNoteId id);

    long firstFreePosition();

    void save(StickyNote stickyNote);

    void remove(StickyNoteId id);
}
