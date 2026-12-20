package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.contents.NoteContents;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NoteFilesService {

    private final NotePictureFilesService notePictureFilesService;
    private final NoteDrawingFilesService noteDrawingFilesService;

    public NoteFilesService(
            NotePictureFilesService notePictureFilesService, NoteDrawingFilesService noteDrawingFilesService) {
        this.notePictureFilesService = notePictureFilesService;
        this.noteDrawingFilesService = noteDrawingFilesService;
    }

    public NoteFiles filesOf(NoteContents notes) {
        List<BackedUpNotePicture> pictures = notePictureFilesService.filesOf(notes.pictures());
        List<BackedUpNoteDrawing> drawings = noteDrawingFilesService.filesOf(notes.drawings());
        return new NoteFiles(pictures, drawings);
    }

    public void store(NoteFiles files) {
        notePictureFilesService.store(files.pictures());
        noteDrawingFilesService.store(files.drawings());
    }
}
