package com.sladamos.flat.domain.plan;

public record FurniturePlace(int x, int y, int rotation) {

    private static final int QUARTER = 90;

    private static final int FULL_TURN = 360;

    private static final PlanValues VALUES = new PlanValues("flat.validation.furniture");

    public FurniturePlace {
        VALUES.position(x);
        VALUES.position(y);
        VALUES.require(rotation >= 0 && rotation < FULL_TURN && rotation % QUARTER == 0);
    }
}
