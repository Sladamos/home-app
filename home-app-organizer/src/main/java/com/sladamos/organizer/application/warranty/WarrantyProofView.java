package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.warranty.ProofKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "OrganizerWarrantyProofView",
        requiredProperties = {"id", "name", "kind"})
public record WarrantyProofView(UUID id, String name, ProofKind kind) {}
