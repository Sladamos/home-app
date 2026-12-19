package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.note.StickyNote;
import com.sladamos.organizer.domain.note.StickyNoteId;
import com.sladamos.organizer.domain.note.StickyNoteRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaStickyNoteRepository implements StickyNoteRepository {

    private final StickyNoteJpaEntityRepository stickyNoteJpaEntityRepository;
    private final StickyNotePersistenceMapper stickyNotePersistenceMapper;

    public JpaStickyNoteRepository(
            StickyNoteJpaEntityRepository stickyNoteJpaEntityRepository,
            StickyNotePersistenceMapper stickyNotePersistenceMapper) {
        this.stickyNoteJpaEntityRepository = stickyNoteJpaEntityRepository;
        this.stickyNotePersistenceMapper = stickyNotePersistenceMapper;
    }

    @Override
    public List<StickyNote> all() {
        return stickyNoteJpaEntityRepository.findAllByOrderByPositionAscEntryNumberDesc().stream()
                .map(stickyNotePersistenceMapper::toStickyNote)
                .toList();
    }

    @Override
    public List<StickyNote> active() {
        return stickyNoteJpaEntityRepository.findAllByTrashedOnIsNullOrderByPositionAscEntryNumberDesc().stream()
                .map(stickyNotePersistenceMapper::toStickyNote)
                .toList();
    }

    @Override
    public List<StickyNote> trashed() {
        return stickyNoteJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(stickyNotePersistenceMapper::toStickyNote)
                .toList();
    }

    @Override
    public Optional<StickyNote> findById(StickyNoteId id) {
        return stickyNoteJpaEntityRepository.findById(id.value()).map(stickyNotePersistenceMapper::toStickyNote);
    }

    @Override
    public StickyNote get(StickyNoteId id) {
        return findById(id).orElseThrow(() -> new OrganizerNotFoundException("organizer.note.notFound"));
    }

    @Override
    public long firstFreePosition() {
        return stickyNoteJpaEntityRepository
                .findFirstByOrderByPositionAsc()
                .map(entity -> entity.getPosition() - 1)
                .orElse(0L);
    }

    @Override
    public void save(StickyNote stickyNote) {
        UUID id = stickyNote.id().value();
        StickyNoteJpaEntity entity =
                stickyNoteJpaEntityRepository.findById(id).orElseGet(() -> new StickyNoteJpaEntity(id));
        stickyNotePersistenceMapper.copy(stickyNote, entity);
        stickyNoteJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(StickyNoteId id) {
        stickyNoteJpaEntityRepository.deleteById(id.value());
        stickyNoteJpaEntityRepository.flush();
    }
}
