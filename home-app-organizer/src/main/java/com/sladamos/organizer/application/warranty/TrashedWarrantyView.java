package com.sladamos.organizer.application.warranty;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerTrashedWarrantyView",
        requiredProperties = {"id", "name", "trashedOn", "purgedOn"})
public record TrashedWarrantyView(UUID id, String name, LocalDate trashedOn, LocalDate purgedOn) {}
