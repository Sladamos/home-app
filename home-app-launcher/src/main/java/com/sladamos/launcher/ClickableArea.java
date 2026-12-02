package com.sladamos.launcher;

import java.awt.Cursor;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import javax.swing.JPanel;

public class ClickableArea implements MouseListener {

    private final JPanel panel;
    private final HighlightBorder highlightBorder;
    private final Runnable onClick;

    public ClickableArea(HighlightBorder highlightBorder, Runnable onClick) {
        this.highlightBorder = highlightBorder;
        this.onClick = onClick;
        this.panel = new JPanel();
        panel.setOpaque(false);
        panel.setBorder(highlightBorder);
        panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        panel.addMouseListener(this);
    }

    public JPanel panel() {
        return panel;
    }

    @Override
    public void mouseEntered(MouseEvent event) {
        highlightBorder.hover(true);
        panel.repaint();
    }

    @Override
    public void mouseExited(MouseEvent event) {
        highlightBorder.hover(false);
        panel.repaint();
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        onClick.run();
    }

    @Override
    public void mousePressed(MouseEvent event) {}

    @Override
    public void mouseReleased(MouseEvent event) {}
}
