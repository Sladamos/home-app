package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CruiseJpaEntityRepository extends JpaRepository<CruiseJpaEntity, UUID> {

    List<CruiseJpaEntity> findAllByOrderByStartsOnDescEntryNumberDesc();

    List<CruiseJpaEntity> findAllByTrashedOnIsNullOrderByStartsOnDescEntryNumberDesc();

    List<CruiseJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();

    @Query("SELECT cruise.id FROM SportCruise cruise JOIN cruise.logbook entry WHERE entry.id = :entryId")
    Optional<UUID> findHolderOf(@Param("entryId") UUID entryId);
}
