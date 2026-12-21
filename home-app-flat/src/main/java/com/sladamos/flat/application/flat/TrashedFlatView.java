package com.sladamos.flat.application.flat;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(requiredProperties = {"id", "name", "trashedOn", "purgedOn"})
public record TrashedFlatView(UUID id, String name, LocalDate trashedOn, LocalDate purgedOn) {}
