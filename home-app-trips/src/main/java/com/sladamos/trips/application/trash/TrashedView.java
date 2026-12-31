package com.sladamos.trips.application.trash;

import com.sladamos.trips.domain.trash.TrashKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "TripsTrashedView",
        requiredProperties = {"kind", "id", "name", "tripId", "tripPlace", "trashedOn"})
public record TrashedView(TrashKind kind, UUID id, String name, UUID tripId, String tripPlace, LocalDate trashedOn) {}
