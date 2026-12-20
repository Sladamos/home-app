package com.sladamos.organizer.domain.page;

import java.time.LocalDate;
import java.util.List;

public interface NoteDrawingRepository {

    List<NoteDrawing> all();

    boolean contains(NoteDrawingId id);

    List<NoteDrawing> unusedAddedBefore(LocalDate day);

    void save(NoteDrawing drawing);

    void remove(NoteDrawingId id);
}
