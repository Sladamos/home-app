package com.sladamos.organizer.application.equipment;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerEquipmentEntryView",
        requiredProperties = {"id", "day", "text"})
public record EquipmentEntryView(UUID id, LocalDate day, String text) {}
