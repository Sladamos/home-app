package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.page.NotePage;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageRepository;
import com.sladamos.organizer.domain.page.NotePageTree;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaNotePageRepository implements NotePageRepository {

    private final NotePageJpaEntityRepository notePageJpaEntityRepository;
    private final NotePagePersistenceMapper notePagePersistenceMapper;

    public JpaNotePageRepository(
            NotePageJpaEntityRepository notePageJpaEntityRepository,
            NotePagePersistenceMapper notePagePersistenceMapper) {
        this.notePageJpaEntityRepository = notePageJpaEntityRepository;
        this.notePagePersistenceMapper = notePagePersistenceMapper;
    }

    @Override
    public NotePageTree tree() {
        List<NotePage> pages = all();
        return new NotePageTree(pages);
    }

    @Override
    public List<NotePage> all() {
        return notePageJpaEntityRepository.findAllByOrderByPositionAscIdAsc().stream()
                .map(notePagePersistenceMapper::toPage)
                .toList();
    }

    @Override
    public Optional<NotePage> findById(NotePageId id) {
        return notePageJpaEntityRepository.findById(id.value()).map(notePagePersistenceMapper::toPage);
    }

    @Override
    public void save(NotePage page) {
        UUID id = page.id().value();
        NotePageJpaEntity entity = notePageJpaEntityRepository.findById(id).orElseGet(() -> new NotePageJpaEntity(id));
        notePagePersistenceMapper.copy(page, entity);
        notePageJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void removeWithSubpages(NotePageId id) {
        notePageJpaEntityRepository.removeWithSubpages(id.value());
    }
}
