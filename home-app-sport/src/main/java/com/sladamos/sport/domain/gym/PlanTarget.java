package com.sladamos.sport.domain.gym;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record PlanTarget(int sets, int countFrom, int countTo, int countStep, int weightStepGrams) {

    private static final int MOST_SETS = 20;
    private static final int MOST_COUNT = 3600;
    private static final int LONGEST_COUNT_STEP = 600;
    private static final int HEAVIEST_STEP = 50000;

    public PlanTarget {
        boolean setsFit = sets >= 1 && sets <= MOST_SETS;
        boolean countsFit = countFrom >= 1 && countTo >= countFrom && countTo <= MOST_COUNT;
        boolean stepsFit = countStep >= 0
                && countStep <= LONGEST_COUNT_STEP
                && weightStepGrams >= 0
                && weightStepGrams <= HEAVIEST_STEP;
        if (!setsFit || !countsFit || !stepsFit) {
            throw new InvalidSportValueException("sport.validation.planTarget");
        }
    }
}
