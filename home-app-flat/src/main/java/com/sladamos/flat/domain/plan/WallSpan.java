package com.sladamos.flat.domain.plan;

public record WallSpan(WallDirection direction, int x, int y, int length) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.opening");

    public WallSpan {
        VALUES.position(x);
        VALUES.position(y);
        VALUES.require(direction != null && length > 0 && length <= RoomArea.LARGEST);
    }
}
