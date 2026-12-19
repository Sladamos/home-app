package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotePageJpaEntityRepository extends JpaRepository<NotePageJpaEntity, UUID> {

    List<NotePageJpaEntity> findAllByOrderByPositionAscIdAsc();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM OrganizerNotePage page WHERE page.id = :id")
    void removeWithSubpages(UUID id);
}
