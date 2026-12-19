package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.page.NoteDrawing;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import com.sladamos.organizer.domain.page.NoteDrawingRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaNoteDrawingRepository implements NoteDrawingRepository {

    private final NoteDrawingJpaEntityRepository noteDrawingJpaEntityRepository;

    public JpaNoteDrawingRepository(NoteDrawingJpaEntityRepository noteDrawingJpaEntityRepository) {
        this.noteDrawingJpaEntityRepository = noteDrawingJpaEntityRepository;
    }

    @Override
    public List<NoteDrawing> all() {
        return noteDrawingJpaEntityRepository.findAllByOrderById().stream()
                .map(this::toDrawing)
                .toList();
    }

    @Override
    public boolean contains(NoteDrawingId id) {
        return noteDrawingJpaEntityRepository.existsById(id.value());
    }

    @Override
    public List<NoteDrawing> unusedAddedBefore(LocalDate day) {
        return noteDrawingJpaEntityRepository.findUnusedAddedBefore(day).stream()
                .map(this::toDrawing)
                .toList();
    }

    @Override
    public void save(NoteDrawing drawing) {
        NoteDrawingJpaEntity entity = new NoteDrawingJpaEntity(drawing.id().value(), drawing.addedOn());
        noteDrawingJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(NoteDrawingId id) {
        noteDrawingJpaEntityRepository.deleteById(id.value());
        noteDrawingJpaEntityRepository.flush();
    }

    private NoteDrawing toDrawing(NoteDrawingJpaEntity entity) {
        return new NoteDrawing(new NoteDrawingId(entity.getId()), entity.getAddedOn());
    }
}
