package com.sladamos.flat.domain.plan;

import java.util.List;

public record FlatPlanLayout(
        List<FlatPlanRoom> rooms,
        List<FlatPlanOpening> openings,
        List<FlatPlanItem> items,
        FlatPlanPicture picture) {

    public static final int MOST_PARTS = 2000;

    private static final PlanValues VALUES = new PlanValues("flat.validation.plan");

    public FlatPlanLayout {
        rooms = rooms == null ? List.of() : List.copyOf(rooms);
        openings = openings == null ? List.of() : List.copyOf(openings);
        items = items == null ? List.of() : List.copyOf(items);
        VALUES.require(rooms.size() + openings.size() + items.size() <= MOST_PARTS);
    }

    public FlatPlanLayout() {
        this(List.of(), List.of(), List.of(), null);
    }
}
