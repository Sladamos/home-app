package com.sladamos.trips.application.trash;

import com.sladamos.trips.domain.trash.TrashKind;
import java.time.LocalDate;
import java.util.UUID;

public record TrashedView(TrashKind kind, UUID id, String name, UUID tripId, String tripPlace, LocalDate trashedOn) {}
