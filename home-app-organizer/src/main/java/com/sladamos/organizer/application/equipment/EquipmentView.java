package com.sladamos.organizer.application.equipment;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "OrganizerEquipmentView",
        requiredProperties = {"id", "name", "model", "serialNumber", "description", "manual", "entries"})
public record EquipmentView(
        UUID id,
        String name,
        String model,
        String serialNumber,
        String description,
        LocalDate boughtOn,
        UUID photoId,
        EquipmentManualView manual,
        List<EquipmentEntryView> entries) {}
