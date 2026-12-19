package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.BackedUpNoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.infrastructure.files.NoteDrawingFileFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ZippedNoteDrawings {

    private static final String DRAWINGS = "note-drawings/";

    private final NoteDrawingFileFormat noteDrawingFileFormat;

    public ZippedNoteDrawings(NoteDrawingFileFormat noteDrawingFileFormat) {
        this.noteDrawingFileFormat = noteDrawingFileFormat;
    }

    public Map<String, byte[]> entriesOf(List<BackedUpNoteDrawing> drawings) {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        for (BackedUpNoteDrawing drawing : drawings) {
            byte[] file = noteDrawingFileFormat.write(drawing.content());
            entries.put(nameOf(drawing.id()), file);
        }
        return entries;
    }

    public List<BackedUpNoteDrawing> drawingsFrom(Map<String, byte[]> entries, List<NoteDrawing> drawings) {
        return drawings.stream()
                .map(NoteDrawing::id)
                .filter(id -> entries.containsKey(nameOf(id)))
                .map(id -> backedUp(id, entries.get(nameOf(id))))
                .toList();
    }

    private BackedUpNoteDrawing backedUp(NoteDrawingId id, byte[] file) {
        NoteDrawingContent content = noteDrawingFileFormat.read(file);
        return new BackedUpNoteDrawing(id, content);
    }

    private String nameOf(NoteDrawingId id) {
        return DRAWINGS + id.value() + ".json";
    }
}
