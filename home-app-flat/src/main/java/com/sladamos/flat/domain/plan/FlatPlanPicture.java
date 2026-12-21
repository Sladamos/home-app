package com.sladamos.flat.domain.plan;

import java.util.UUID;

public record FlatPlanPicture(UUID photoId, FloorPlanArea area, boolean shown) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.floorPlan");

    public FlatPlanPicture {
        VALUES.require(photoId != null && area != null);
    }
}
