package com.sladamos.sport.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrackJpaEntityRepository extends JpaRepository<TrackJpaEntity, UUID> {

    @Query("SELECT track FROM SportTrack track WHERE track.storedOn < :day"
            + " AND NOT EXISTS (SELECT route FROM SportRoute route WHERE route.trackId = track.id)"
            + " AND NOT EXISTS (SELECT trip FROM SportTrip trip WHERE trip.trackId = track.id)")
    List<TrackJpaEntity> findUnusedStoredBefore(@Param("day") LocalDate day);
}
