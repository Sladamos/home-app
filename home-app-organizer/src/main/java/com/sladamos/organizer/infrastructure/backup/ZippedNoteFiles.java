package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.BackedUpNoteDrawing;
import com.sladamos.organizer.application.backup.BackedUpNotePicture;
import com.sladamos.organizer.application.backup.NoteFiles;
import com.sladamos.organizer.domain.contents.NoteContents;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ZippedNoteFiles {

    private final ZippedNotePictures zippedNotePictures;
    private final ZippedNoteDrawings zippedNoteDrawings;

    public ZippedNoteFiles(ZippedNotePictures zippedNotePictures, ZippedNoteDrawings zippedNoteDrawings) {
        this.zippedNotePictures = zippedNotePictures;
        this.zippedNoteDrawings = zippedNoteDrawings;
    }

    public Map<String, byte[]> entriesOf(NoteFiles files) {
        Map<String, byte[]> pictures = zippedNotePictures.entriesOf(files.pictures());
        Map<String, byte[]> drawings = zippedNoteDrawings.entriesOf(files.drawings());
        Map<String, byte[]> entries = new LinkedHashMap<>(pictures);
        entries.putAll(drawings);
        return entries;
    }

    public NoteFiles filesFrom(Map<String, byte[]> entries, NoteContents notes) {
        List<BackedUpNotePicture> pictures = zippedNotePictures.picturesFrom(entries, notes.pictures());
        List<BackedUpNoteDrawing> drawings = zippedNoteDrawings.drawingsFrom(entries, notes.drawings());
        return new NoteFiles(pictures, drawings);
    }
}
