package com.sladamos.organizer.domain.page;

import java.util.Optional;

public interface NoteDrawingStorage {

    void store(NoteDrawingId id, NoteDrawingContent content);

    Optional<NoteDrawingContent> load(NoteDrawingId id);

    void remove(NoteDrawingId id);
}
