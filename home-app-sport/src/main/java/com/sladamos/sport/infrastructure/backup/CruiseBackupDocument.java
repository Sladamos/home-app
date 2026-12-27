package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.sailing.CrewRole;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CruiseBackupDocument(
        UUID id,
        String name,
        LocalDate from,
        LocalDate to,
        String yacht,
        CrewRole role,
        String skipper,
        String crew,
        Integer hours,
        Integer nightHours,
        List<WaypointBackupDocument> waypoints,
        List<LogbookEntryBackupDocument> logbook,
        LocalDate trashedOn) {}
