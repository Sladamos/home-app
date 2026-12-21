package com.sladamos.flat.domain.plan;

import java.util.stream.DoubleStream;

public record FloorPlanArea(double x, double y, double width, double length) {

    private static final PlanValues VALUES = new PlanValues("flat.validation.floorPlan");

    public FloorPlanArea {
        boolean near = DoubleStream.of(x, y, width, length)
                .allMatch(value -> Double.isFinite(value) && Math.abs(value) <= PlanValues.FARTHEST);
        VALUES.require(near && width > 0 && length > 0);
    }
}
