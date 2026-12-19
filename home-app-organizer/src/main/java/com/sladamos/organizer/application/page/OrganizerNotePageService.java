package com.sladamos.organizer.application.page;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageContentRepository;
import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePagePlace;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePageTree;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerNotePageService {

    private static final String EMPTY_DOCUMENT = "{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\"}]}";

    private final NotePageRepository notePageRepository;
    private final NotePageContentRepository notePageContentRepository;
    private final NotePageViewMapper notePageViewMapper;

    public OrganizerNotePageService(
            NotePageRepository notePageRepository,
            NotePageContentRepository notePageContentRepository,
            NotePageViewMapper notePageViewMapper) {
        this.notePageRepository = notePageRepository;
        this.notePageContentRepository = notePageContentRepository;
        this.notePageViewMapper = notePageViewMapper;
    }

    @Transactional(readOnly = true)
    public List<NotePageView> all() {
        NotePageTree tree = notePageRepository.tree();
        return tree.active().stream().map(notePageViewMapper::viewOf).toList();
    }

    public PutOutcome add(AddNotePageCommand command) {
        Optional<NotePage> existing = notePageRepository.findById(command.id());
        if (existing.isPresent()) {
            return PutOutcome.ALREADY_EXISTED;
        }
        NotePageTree tree = notePageRepository.tree();
        command.parentId().ifPresent(tree::requireActive);
        NotePagePlace place = tree.lastPlaceIn(command.parentId());
        notePageRepository.save(new NotePage(command.id(), command.title(), place));
        NotePageDocument empty = new NotePageDocument(EMPTY_DOCUMENT, "");
        notePageContentRepository.save(new NotePageContent(command.id(), empty, 0));
        return PutOutcome.CREATED;
    }

    public void move(MoveNotePageCommand command) {
        NotePageTree tree = notePageRepository.tree();
        List<NotePage> moved = tree.moved(command.id(), command.parentId(), command.beforeId());
        moved.forEach(notePageRepository::save);
    }

    public void pin(NotePageId id) {
        changePin(id, true);
    }

    public void unpin(NotePageId id) {
        changePin(id, false);
    }

    private void changePin(NotePageId id, boolean pinned) {
        NotePageTree tree = notePageRepository.tree();
        NotePage page = tree.requireActive(id);
        notePageRepository.save(page.pinned(pinned));
    }
}
