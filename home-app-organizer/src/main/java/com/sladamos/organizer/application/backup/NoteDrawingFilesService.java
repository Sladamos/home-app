package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.NoteDrawingStorage;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NoteDrawingFilesService {

    private static final Logger log = LoggerFactory.getLogger(NoteDrawingFilesService.class);

    private final NoteDrawingStorage noteDrawingStorage;

    public NoteDrawingFilesService(NoteDrawingStorage noteDrawingStorage) {
        this.noteDrawingStorage = noteDrawingStorage;
    }

    public List<BackedUpNoteDrawing> filesOf(List<NoteDrawing> drawings) {
        return drawings.stream()
                .map(NoteDrawing::id)
                .map(this::backedUp)
                .flatMap(Optional::stream)
                .toList();
    }

    public void store(List<BackedUpNoteDrawing> drawings) {
        drawings.forEach(drawing -> noteDrawingStorage.store(drawing.id(), drawing.content()));
    }

    private Optional<BackedUpNoteDrawing> backedUp(NoteDrawingId id) {
        Optional<NoteDrawingContent> stored = noteDrawingStorage.load(id);
        if (stored.isEmpty()) {
            log.warn("The drawing {} is missing, so the backup goes without it", id.value());
        }
        return stored.map(content -> new BackedUpNoteDrawing(id, content));
    }
}
