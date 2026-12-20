package com.sladamos.organizer.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NoteDrawingJpaEntityRepository extends JpaRepository<NoteDrawingJpaEntity, UUID> {

    List<NoteDrawingJpaEntity> findAllByOrderById();

    @Query(
            """
            SELECT drawing FROM OrganizerNoteDrawing drawing
            WHERE drawing.addedOn < :day AND NOT EXISTS (
                SELECT content.pageId FROM OrganizerNotePageContent content
                WHERE LOCATE(LOWER(CAST(drawing.id AS string)), content.document) > 0)
            """)
    List<NoteDrawingJpaEntity> findUnusedAddedBefore(LocalDate day);
}
