package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePageTree;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerNotePageTrashService {

    private final NotePageRepository notePageRepository;
    private final NotePageViewMapper notePageViewMapper;
    private final Clock clock;

    public OrganizerNotePageTrashService(
            NotePageRepository notePageRepository,
            NotePageViewMapper notePageViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.notePageRepository = notePageRepository;
        this.notePageViewMapper = notePageViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedNotePageView> all() {
        NotePageTree tree = notePageRepository.tree();
        return notePageRepository.all().stream()
                .filter(NotePage::isInTrash)
                .map(page -> notePageViewMapper.trashedViewOf(page, tree.subpagesInTrashWith(page.id())))
                .sorted(Comparator.comparing(TrashedNotePageView::trashedOn).reversed())
                .toList();
    }

    public void moveToTrash(NotePageId id) {
        NotePageTree tree = notePageRepository.tree();
        NotePage page = tree.get(id);
        LocalDate today = LocalDate.now(clock);
        notePageRepository.save(page.trashed(today));
    }

    public void restore(NotePageId id) {
        NotePageTree tree = notePageRepository.tree();
        NotePage restored = tree.get(id).restored();
        boolean parentIsThere = restored.place()
                .parentId()
                .map(tree::get)
                .filter(parent -> !tree.isActive(parent))
                .isEmpty();
        NotePage placed = parentIsThere ? restored : restored.placed(tree.lastPlaceIn(Optional.empty()));
        notePageRepository.save(placed);
    }

    public void empty() {
        removeForGood(NotePage::isInTrash);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        removeForGood(page -> page.isDueForPurge(today));
    }

    private void removeForGood(Predicate<NotePage> chosen) {
        notePageRepository.all().stream()
                .filter(chosen)
                .map(NotePage::id)
                .forEach(notePageRepository::removeWithSubpages);
    }
}
