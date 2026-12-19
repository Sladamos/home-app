package com.sladamos.organizer.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NotePictureJpaEntityRepository extends JpaRepository<NotePictureJpaEntity, UUID> {

    List<NotePictureJpaEntity> findAllByOrderById();

    @Query(
            """
            SELECT picture FROM OrganizerNotePicture picture
            WHERE picture.addedOn < :day AND NOT EXISTS (
                SELECT content.pageId FROM OrganizerNotePageContent content
                WHERE LOCATE(LOWER(CAST(picture.id AS string)), content.document) > 0)
            """)
    List<NotePictureJpaEntity> findUnusedAddedBefore(LocalDate day);
}
