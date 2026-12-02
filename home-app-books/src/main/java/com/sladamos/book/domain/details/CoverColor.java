package com.sladamos.book.domain.details;

public enum CoverColor {
    BLACK,
    GRAY,
    SILVER,
    WHITE,
    BEIGE,
    BROWN,
    GOLD,
    YELLOW,
    ORANGE,
    RED,
    PINK,
    FUCHSIA,
    PURPLE,
    DARK_BLUE,
    BLUE,
    TURQUOISE,
    DARK_GREEN,
    GREEN,
    LIGHT_GREEN,
    MULTICOLOR;

    public static final CoverColor DEFAULT = PURPLE;

    public CoverColor family() {
        return switch (this) {
            case DARK_BLUE -> BLUE;
            case DARK_GREEN, LIGHT_GREEN -> GREEN;
            default -> this;
        };
    }

    public boolean belongsTo(CoverColor wanted) {
        return this == wanted || family() == wanted;
    }
}
