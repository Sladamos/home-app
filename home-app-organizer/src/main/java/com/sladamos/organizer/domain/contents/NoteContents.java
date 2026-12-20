package com.sladamos.organizer.domain.contents;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageTree;
import com.sladamos.organizer.domain.page.NotePicture;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record NoteContents(
        List<StickyNote> stickyNotes,
        List<NotePage> pages,
        List<NotePageContent> pageContents,
        List<NotePicture> pictures,
        List<NoteDrawing> drawings) {

    public NoteContents {
        stickyNotes = List.copyOf(stickyNotes);
        pages = List.copyOf(pages);
        pageContents = List.copyOf(pageContents);
        pictures = List.copyOf(pictures);
        drawings = List.copyOf(drawings);
        Set<NotePageId> pageIds = new NotePageTree(pages).ids();
        Set<NotePageId> writtenIds =
                pageContents.stream().map(NotePageContent::pageId).collect(Collectors.toSet());
        if (!pageIds.equals(writtenIds)) {
            throw new InvalidOrganizerValueException("organizer.validation.contents");
        }
    }

    public NotePageTree tree() {
        return new NotePageTree(pages);
    }
}
