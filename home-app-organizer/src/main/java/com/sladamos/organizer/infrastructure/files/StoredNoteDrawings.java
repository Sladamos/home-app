package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.NoteDrawingStorage;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StoredNoteDrawings implements NoteDrawingStorage {

    private static final String FOLDER = "note-drawings/";

    private final OrganizerFiles organizerFiles;
    private final NoteDrawingFileFormat noteDrawingFileFormat;

    public StoredNoteDrawings(OrganizerFiles organizerFiles, NoteDrawingFileFormat noteDrawingFileFormat) {
        this.organizerFiles = organizerFiles;
        this.noteDrawingFileFormat = noteDrawingFileFormat;
    }

    @Override
    public void store(NoteDrawingId id, NoteDrawingContent content) {
        OrganizerFile file = fileOf(id);
        byte[] bytes = noteDrawingFileFormat.write(content);
        organizerFiles.write(file, bytes);
    }

    @Override
    public Optional<NoteDrawingContent> load(NoteDrawingId id) {
        OrganizerFile file = fileOf(id);
        return organizerFiles.read(file).map(noteDrawingFileFormat::read);
    }

    @Override
    public void remove(NoteDrawingId id) {
        OrganizerFile file = fileOf(id);
        organizerFiles.delete(file);
    }

    private OrganizerFile fileOf(NoteDrawingId id) {
        return new OrganizerFile(FOLDER + id.value() + ".json", "application/json");
    }
}
