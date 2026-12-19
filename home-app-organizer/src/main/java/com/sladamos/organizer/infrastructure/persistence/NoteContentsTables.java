package com.sladamos.organizer.infrastructure.persistence;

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

    public NoteContentsTables(
            StickyNoteRepository stickyNoteRepository,
            NotePageRepository notePageRepository,
            NotePageContentRepository notePageContentRepository,
            NotePictureRepository notePictureRepository) {
        this.stickyNoteRepository = stickyNoteRepository;
        this.notePageRepository = notePageRepository;
        this.notePageContentRepository = notePageContentRepository;
        this.notePictureRepository = notePictureRepository;
    }

    public NoteContents current() {
        List<StickyNote> stickyNotes = stickyNoteRepository.all();
        List<NotePage> pages = notePageRepository.all();
        List<NotePageContent> pageContents = notePageContentRepository.all();
        List<NotePicture> pictures = notePictureRepository.all();
        return new NoteContents(stickyNotes, pages, pageContents, pictures);
    }

    public void fill(NoteContents notes) {
        notes.stickyNotes().forEach(stickyNoteRepository::save);
        notes.tree().fromTheTop().forEach(notePageRepository::save);
        notes.pageContents().forEach(notePageContentRepository::save);
        notes.pictures().forEach(notePictureRepository::save);
    }
}
