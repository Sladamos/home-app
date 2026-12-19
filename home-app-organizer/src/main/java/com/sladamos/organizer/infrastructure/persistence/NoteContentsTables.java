package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.page.NoteDrawingRepository;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.contents.NoteContents;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteRepository;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageContentRepository;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureRepository;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class NoteContentsTables {

    private final StickyNoteRepository stickyNoteRepository;
    private final NotePageRepository notePageRepository;
    private final NotePageContentRepository notePageContentRepository;
    private final NotePictureRepository notePictureRepository;
    private final NoteDrawingRepository noteDrawingRepository;

    public NoteContentsTables(
            StickyNoteRepository stickyNoteRepository,
            NotePageRepository notePageRepository,
            NotePageContentRepository notePageContentRepository,
            NotePictureRepository notePictureRepository,
            NoteDrawingRepository noteDrawingRepository) {
        this.stickyNoteRepository = stickyNoteRepository;
        this.notePageRepository = notePageRepository;
        this.notePageContentRepository = notePageContentRepository;
        this.notePictureRepository = notePictureRepository;
        this.noteDrawingRepository = noteDrawingRepository;
    }

    public NoteContents current() {
        List<StickyNote> stickyNotes = stickyNoteRepository.all();
        List<NotePage> pages = notePageRepository.all();
        List<NotePageContent> pageContents = notePageContentRepository.all();
        List<NotePicture> pictures = notePictureRepository.all();
        List<NoteDrawing> drawings = noteDrawingRepository.all();
        return new NoteContents(stickyNotes, pages, pageContents, pictures, drawings);
    }

    public void fill(NoteContents notes) {
        notes.stickyNotes().forEach(stickyNoteRepository::save);
        notes.tree().fromTheTop().forEach(notePageRepository::save);
        notes.pageContents().forEach(notePageContentRepository::save);
        notes.pictures().forEach(notePictureRepository::save);
        notes.drawings().forEach(noteDrawingRepository::save);
    }
}
