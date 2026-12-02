package com.sladamos.launcher;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.border.Border;

public class HighlightBorder implements Border {

    private static final int CORNER = 10;

    private final Insets padding;
    private final Color highlight;
    private boolean highlighted;

    public HighlightBorder(Insets padding, Color highlight) {
        this.padding = padding;
        this.highlight = highlight;
    }

    public void highlight(boolean shown) {
        highlighted = shown;
    }

    @Override
    public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
        if (!highlighted) {
            return;
        }
        Graphics2D graphics2D = (Graphics2D) graphics.create();
        graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.setColor(highlight);
        graphics2D.fillRoundRect(x, y, width, height, CORNER, CORNER);
        graphics2D.dispose();
    }

    @Override
    public Insets getBorderInsets(Component component) {
        return padding;
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }
}
