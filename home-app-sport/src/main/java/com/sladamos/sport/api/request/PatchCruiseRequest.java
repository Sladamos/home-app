package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(name = "PatchSportCruiseRequest")
public record PatchCruiseRequest(
        String name,
        LocalDate from,
        LocalDate to,
        CruiseBoardRequest board,
        SailingHoursRequest sailing,
        List<WaypointRequest> waypoints) {}
