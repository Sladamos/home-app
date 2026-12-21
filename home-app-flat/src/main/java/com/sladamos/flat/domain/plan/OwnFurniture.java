package com.sladamos.flat.domain.plan;

import java.util.UUID;

public record OwnFurniture(UUID id, String name, String look, String color, FurnitureSize size) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.furniture");

    public OwnFurniture {
        name = VALUES.name(name);
        look = VALUES.look(look);
        color = VALUES.color(color);
        VALUES.require(size != null);
    }
}
