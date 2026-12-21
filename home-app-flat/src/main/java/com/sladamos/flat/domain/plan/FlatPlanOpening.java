package com.sladamos.flat.domain.plan;

import java.util.UUID;

public record FlatPlanOpening(UUID id, OpeningKind kind, WallSpan span) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.opening");

    public FlatPlanOpening {
        VALUES.require(id != null && kind != null && span != null);
    }
}
