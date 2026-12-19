package com.sladamos.organizer.application.note;

import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerStickyNoteTrashService {

    private final StickyNoteRepository stickyNoteRepository;
    private final StickyNoteViewMapper stickyNoteViewMapper;
    private final Clock clock;

    public OrganizerStickyNoteTrashService(
            StickyNoteRepository stickyNoteRepository,
            StickyNoteViewMapper stickyNoteViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.stickyNoteRepository = stickyNoteRepository;
        this.stickyNoteViewMapper = stickyNoteViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedStickyNoteView> all() {
        return stickyNoteRepository.trashed().stream()
                .map(stickyNoteViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(StickyNoteId id) {
        StickyNote stickyNote = stickyNoteRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        StickyNote trashed = stickyNote.trashed(today);
        stickyNoteRepository.save(trashed);
    }

    public void restore(StickyNoteId id) {
        StickyNote stickyNote = stickyNoteRepository.get(id);
        StickyNote restored = stickyNote.restored();
        stickyNoteRepository.save(restored);
    }

    public void empty() {
        List<StickyNote> trashed = stickyNoteRepository.trashed();
        trashed.stream().map(StickyNote::id).forEach(stickyNoteRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<StickyNote> trashed = stickyNoteRepository.trashed();
        trashed.stream()
                .filter(stickyNote -> stickyNote.isDueForPurge(today))
                .map(StickyNote::id)
                .forEach(stickyNoteRepository::remove);
    }
}
