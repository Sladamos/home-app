package com.sladamos.organizer.application.equipment;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerTrashedEquipmentView",
        requiredProperties = {"id", "name", "trashedOn", "purgedOn"})
public record TrashedEquipmentView(UUID id, String name, LocalDate trashedOn, LocalDate purgedOn) {}
