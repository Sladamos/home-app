package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StickyNoteJpaEntityRepository extends JpaRepository<StickyNoteJpaEntity, UUID> {

    List<StickyNoteJpaEntity> findAllByOrderByPositionAscEntryNumberDesc();

    List<StickyNoteJpaEntity> findAllByTrashedOnIsNullOrderByPositionAscEntryNumberDesc();

    List<StickyNoteJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();

    Optional<StickyNoteJpaEntity> findFirstByOrderByPositionAsc();
}
