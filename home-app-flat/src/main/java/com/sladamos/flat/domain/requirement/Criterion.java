package com.sladamos.flat.domain.requirement;

public enum Criterion {
    COST(true),
    COMMUTE(true),
    SIZE(true),
    PETS(false),
    BRIGHT(false),
    QUIET(false),
    KITCHEN(false),
    BALCONY(false),
    LIFT(false),
    WASHER(false),
    STORAGE(false);

    private final boolean limited;

    Criterion(boolean limited) {
        this.limited = limited;
    }

    public boolean isLimited() {
        return limited;
    }
}
