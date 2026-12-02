package com.sladamos.launcher;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class TrayMenu {

    private static final int WIDTH = 250;
    private static final int CORNER = 16;
    private static final int GAP_TO_CURSOR = 8;
    private static final int LOGO_SIZE = 28;
    private static final float GLYPH_SIZE = 15f;
    private static final Insets ROW_PADDING = new Insets(9, 12, 9, 12);

    private final JDialog dialog = new JDialog();
    private final Font glyphFont = new WindowsGlyphs().font(GLYPH_SIZE);

    public TrayMenu(TrayMenuHeader menuHeader, List<TrayMenuItem> items) {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE), BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        content.add(header(menuHeader));
        content.add(divider());
        items.forEach(item -> content.add(row(item)));
        dialog.setUndecorated(true);
        dialog.setType(Window.Type.UTILITY);
        dialog.setAlwaysOnTop(true);
        dialog.setContentPane(content);
        dialog.addWindowFocusListener(new HideWhenFocusLost());
        dialog.addKeyListener(new HideOnEscape());
    }

    public void showAt(Point cursor) {
        dialog.pack();
        Dimension size = new Dimension(WIDTH, dialog.getHeight());
        dialog.setSize(size);
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        dialog.setLocation(placeNear(cursor, size));
        dialog.setVisible(true);
        dialog.toFront();
        dialog.requestFocus();
    }

    public void hide() {
        dialog.setVisible(false);
    }

    private Point placeNear(Point cursor, Dimension size) {
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int left = Math.min(cursor.x - size.width / 2, screen.x + screen.width - size.width - GAP_TO_CURSOR);
        int top = cursor.y - size.height - GAP_TO_CURSOR;
        int insideLeft = Math.max(left, screen.x + GAP_TO_CURSOR);
        int insideTop = Math.max(Math.min(top, screen.y + screen.height - size.height - GAP_TO_CURSOR), screen.y);
        return new Point(insideLeft, insideTop);
    }

    private JComponent header(TrayMenuHeader menuHeader) {
        Image scaledLogo = menuHeader.logo().getScaledInstance(LOGO_SIZE, LOGO_SIZE, Image.SCALE_SMOOTH);
        JLabel logoLabel = new JLabel(new ImageIcon(scaledLogo));
        logoLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
        JLabel titleLabel = label(menuHeader.title(), DesktopPalette.TITLE_FONT);
        JLabel subtitleLabel = label(menuHeader.subtitle(), DesktopPalette.SMALL_FONT);
        subtitleLabel.setForeground(DesktopPalette.MUTED);
        JPanel texts = new JPanel();
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.setOpaque(false);
        texts.add(titleLabel);
        texts.add(subtitleLabel);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(6, 8, 10, 8));
        header.add(logoLabel, BorderLayout.WEST);
        header.add(texts, BorderLayout.CENTER);
        return header;
    }

    private JComponent divider() {
        JPanel divider = new JPanel();
        divider.setBackground(DesktopPalette.DIVIDER);
        divider.setPreferredSize(new Dimension(WIDTH, 1));
        JPanel spaced = new JPanel(new BorderLayout());
        spaced.setOpaque(false);
        spaced.setBorder(BorderFactory.createEmptyBorder(0, 4, 6, 4));
        spaced.add(divider, BorderLayout.CENTER);
        return spaced;
    }

    private JComponent row(TrayMenuItem item) {
        JLabel glyphLabel = label(item.glyph(), glyphFont);
        glyphLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        JLabel textLabel = label(item.label(), DesktopPalette.ITEM_FONT);
        HighlightColors colors = new HighlightColors(HighlightColors.NONE, DesktopPalette.ACCENT);
        HighlightBorder highlightBorder = new HighlightBorder(ROW_PADDING, colors);
        ClickableArea clickableArea = new ClickableArea(highlightBorder, () -> choose(item));
        JPanel row = clickableArea.panel();
        row.setLayout(new BorderLayout());
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        row.add(glyphLabel, BorderLayout.WEST);
        row.add(textLabel, BorderLayout.CENTER);
        return row;
    }

    private void choose(TrayMenuItem item) {
        hide();
        item.action().run();
    }

    private JLabel label(String text, Font font) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(DesktopPalette.TEXT);
        return label;
    }

    private class HideWhenFocusLost implements WindowFocusListener {

        @Override
        public void windowGainedFocus(WindowEvent event) {}

        @Override
        public void windowLostFocus(WindowEvent event) {
            hide();
        }
    }

    private class HideOnEscape implements KeyListener {

        @Override
        public void keyTyped(KeyEvent event) {}

        @Override
        public void keyPressed(KeyEvent event) {
            if (event.getKeyCode() == KeyEvent.VK_ESCAPE) {
                hide();
            }
        }

        @Override
        public void keyReleased(KeyEvent event) {}
    }
}
