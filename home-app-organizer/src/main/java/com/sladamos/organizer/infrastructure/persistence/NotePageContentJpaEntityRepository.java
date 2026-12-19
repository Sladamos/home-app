package com.sladamos.organizer.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface NotePageContentJpaEntityRepository extends JpaRepository<NotePageContentJpaEntity, UUID> {

    @Query(
            """
            SELECT content FROM OrganizerNotePageContent content
            JOIN OrganizerNotePage page ON page.id = content.pageId
            ORDER BY page.position, page.id
            """)
    List<NotePageContentJpaEntity> findAllInPageOrder();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<NotePageContentJpaEntity> findToChangeByPageId(UUID pageId);

    @Query(
            """
            SELECT content.pageId AS pageId, content.plainText AS plainText
            FROM OrganizerNotePageContent content
            JOIN OrganizerNotePage page ON page.id = content.pageId
            WHERE LOCATE(:words, function('translate' as String,
                    LOWER(content.plainText), 'ąćęłńóśźż', 'acelnoszz')) > 0
                OR LOCATE(:words, function('translate' as String,
                    LOWER(page.title), 'ąćęłńóśźż', 'acelnoszz')) > 0
            """)
    List<NotePageMatchProjection> findMatching(String words);
}
