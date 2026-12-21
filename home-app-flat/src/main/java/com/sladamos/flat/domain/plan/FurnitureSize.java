package com.sladamos.flat.domain.plan;

import java.util.stream.IntStream;

public record FurnitureSize(int width, int depth, int height) {

    public static final int LARGEST = 1000;

    private static final PlanValues VALUES = new PlanValues("flat.validation.furniture");

    public FurnitureSize {
        boolean possible = IntStream.of(width, depth, height).allMatch(value -> value > 0 && value <= LARGEST);
        VALUES.require(possible);
    }
}
