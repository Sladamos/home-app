package com.sladamos.organizer.application.equipment;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "OrganizerEquipmentManualView")
public record EquipmentManualView(
        String link,
        @Schema(description = "Name of the PDF, when the file is on this computer") String fileName) {}
