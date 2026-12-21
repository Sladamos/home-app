package com.sladamos.flat.domain.plan;

import java.util.UUID;

public record FlatPlanRoom(UUID id, String name, RoomArea area, FloorKind floor) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.room");

    public FlatPlanRoom {
        name = VALUES.name(name);
        VALUES.require(id != null && area != null && floor != null);
    }
}
