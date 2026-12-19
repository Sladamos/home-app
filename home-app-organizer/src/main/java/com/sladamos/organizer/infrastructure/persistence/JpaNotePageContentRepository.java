package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.page.NotePageContent;
import com.sladamos.organizer.domain.page.NotePageContentRepository;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageMatch;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaNotePageContentRepository implements NotePageContentRepository {

    private final NotePageContentJpaEntityRepository notePageContentJpaEntityRepository;
    private final NotePagePersistenceMapper notePagePersistenceMapper;

    public JpaNotePageContentRepository(
            NotePageContentJpaEntityRepository notePageContentJpaEntityRepository,
            NotePagePersistenceMapper notePagePersistenceMapper) {
        this.notePageContentJpaEntityRepository = notePageContentJpaEntityRepository;
        this.notePagePersistenceMapper = notePagePersistenceMapper;
    }

    @Override
    public List<NotePageContent> all() {
        return notePageContentJpaEntityRepository.findAllInPageOrder().stream()
                .map(notePagePersistenceMapper::toContent)
                .toList();
    }

    @Override
    public NotePageContent get(NotePageId pageId) {
        Optional<NotePageContentJpaEntity> entity = notePageContentJpaEntityRepository.findById(pageId.value());
        return contentFrom(entity);
    }

    @Override
    public NotePageContent getToChange(NotePageId pageId) {
        Optional<NotePageContentJpaEntity> entity =
                notePageContentJpaEntityRepository.findToChangeByPageId(pageId.value());
        return contentFrom(entity);
    }

    @Override
    public List<NotePageMatch> matching(String words) {
        String lowerCase = words.toLowerCase(Locale.ROOT);
        return notePageContentJpaEntityRepository.findMatching(lowerCase).stream()
                .map(match -> new NotePageMatch(new NotePageId(match.getPageId()), match.getPlainText()))
                .toList();
    }

    @Override
    public void save(NotePageContent content) {
        UUID pageId = content.pageId().value();
        NotePageContentJpaEntity entity = notePageContentJpaEntityRepository
                .findById(pageId)
                .orElseGet(() -> new NotePageContentJpaEntity(pageId));
        notePagePersistenceMapper.copy(content, entity);
        notePageContentJpaEntityRepository.saveAndFlush(entity);
    }

    private NotePageContent contentFrom(Optional<NotePageContentJpaEntity> entity) {
        return entity.map(notePagePersistenceMapper::toContent)
                .orElseThrow(() -> new OrganizerNotFoundException("organizer.page.notFound"));
    }
}
