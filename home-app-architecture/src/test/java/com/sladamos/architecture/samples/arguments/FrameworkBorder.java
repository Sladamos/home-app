package com.sladamos.architecture.samples.arguments;

import java.awt.Component;
import java.awt.Graphics;
import javax.swing.border.EmptyBorder;

public class FrameworkBorder extends EmptyBorder {

    public FrameworkBorder() {
        super(1, 1, 1, 1);
    }

    @Override
    public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
        graphics.drawRect(x, y, width, height);
    }
}
