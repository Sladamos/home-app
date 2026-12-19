package com.sladamos.organizer.application.warranty;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "OrganizerWarrantyView",
        requiredProperties = {"id", "name", "shop", "description", "validUntil", "proofs"})
public record WarrantyView(
        UUID id,
        String name,
        String shop,
        String description,
        LocalDate boughtOn,
        LocalDate validUntil,
        WarrantyReminderView reminder,
        UUID equipmentId,
        List<WarrantyProofView> proofs) {}
