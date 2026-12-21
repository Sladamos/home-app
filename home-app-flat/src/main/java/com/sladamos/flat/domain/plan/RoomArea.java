package com.sladamos.flat.domain.plan;

public record RoomArea(int x, int y, int width, int length) {

    public static final int LARGEST = 5000;

    private static final PlanValues VALUES = new PlanValues("flat.validation.room");

    public RoomArea {
        VALUES.position(x);
        VALUES.position(y);
        VALUES.require(width > 0 && width <= LARGEST && length > 0 && length <= LARGEST);
    }
}
