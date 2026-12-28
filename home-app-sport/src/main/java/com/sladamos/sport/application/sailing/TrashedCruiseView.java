package com.sladamos.sport.application.sailing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportTrashedCruiseView",
        requiredProperties = {"id", "name", "from", "to", "trashedOn", "purgedOn"})
public record TrashedCruiseView(
        UUID id, String name, LocalDate from, LocalDate to, LocalDate trashedOn, LocalDate purgedOn) {}
