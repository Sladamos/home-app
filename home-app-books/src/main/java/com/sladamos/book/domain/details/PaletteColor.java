package com.sladamos.book.domain.details;

public enum PaletteColor {
    BLACK("#1f1f23"),
    GRAY("#6b6b74"),
    SILVER("#aeb6c1"),
    WHITE("#efece4"),
    BEIGE("#d6c29c"),
    BROWN("#7a5134"),
    GOLD("#b8891a"),
    YELLOW("#e8b923"),
    ORANGE("#dd6f1f"),
    RED("#b3262d"),
    PINK("#e27aa1"),
    FUCHSIA("#b51f72"),
    PURPLE("#6d28d9"),
    DARK_BLUE("#1d2f6b"),
    BLUE("#2f73c9"),
    TURQUOISE("#1f9894"),
    DARK_GREEN("#1c4d2e"),
    GREEN("#2f8a3e"),
    LIGHT_GREEN("#86bd45"),
    MULTICOLOR("#c4b5fd");

    private final String hex;

    PaletteColor(String hex) {
        this.hex = hex;
    }

    public String hex() {
        return hex;
    }

    public CoverColor color() {
        return new CoverColor(hex);
    }

    public PaletteColor family() {
        return switch (this) {
            case DARK_BLUE -> BLUE;
            case DARK_GREEN, LIGHT_GREEN -> GREEN;
            default -> this;
        };
    }

    public boolean belongsTo(PaletteColor wanted) {
        return this == wanted || family() == wanted;
    }
}
