package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.CrewRole;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "SportCruiseView",
        requiredProperties = {
            "id",
            "name",
            "from",
            "to",
            "yacht",
            "role",
            "skipper",
            "crew",
            "hours",
            "nightHours",
            "waypoints",
            "logbook"
        })
public record CruiseView(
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
        List<WaypointView> waypoints,
        List<LogbookEntryView> logbook) {}
