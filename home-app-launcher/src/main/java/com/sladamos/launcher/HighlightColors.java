package com.sladamos.launcher;

import java.awt.Color;

public record HighlightColors(Color resting, Color hovered) {

    public static final Color NONE = new Color(0, 0, 0, 0);
}
