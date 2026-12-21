package com.sladamos.flat.domain.plan;

import java.util.UUID;

public record FlatPlanItem(
        UUID id, String name, String look, String color, FurniturePlace place, FurnitureSize size) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.furniture");

    public FlatPlanItem {
        name = VALUES.name(name);
        look = VALUES.look(look);
        color = VALUES.color(color);
        VALUES.require(id != null && place != null && size != null);
    }
}
