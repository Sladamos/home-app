package com.sladamos.launcher;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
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
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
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
import javax.swing.SwingConstants;

public class TrayMenu {

    private static final Color SURFACE = new Color(0x1d, 0x19, 0x27);
    private static final Color OUTLINE = new Color(0x3a, 0x2f, 0x52);
    private static final Color TEXT = new Color(0xf3, 0xef, 0xff);
    private static final Color MUTED = new Color(0xa8, 0x9f, 0xc0);
    private static final Color HIGHLIGHT = new Color(0x6d, 0x28, 0xd9);
    private static final Color DIVIDER = new Color(0x2e, 0x27, 0x40);
    private static final String GLYPH_FONT = "Segoe Fluent Icons";
    private static final String FALLBACK_GLYPH_FONT = "Segoe MDL2 Assets";
    private static final Font TITLE_FONT = new Font("Segoe UI Semibold", Font.PLAIN, 15);
    private static final Font SUBTITLE_FONT = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font ITEM_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final int WIDTH = 250;
    private static final int CORNER = 16;
    private static final int GAP_TO_CURSOR = 8;
    private static final int LOGO_SIZE = 28;

    private final JDialog dialog = new JDialog();
    private final Font glyphFont = glyphFont();

    public TrayMenu(TrayMenuHeader menuHeader, List<TrayMenuItem> items) {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(OUTLINE), BorderFactory.createEmptyBorder(8, 8, 8, 8)));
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
        JLabel titleLabel = label(menuHeader.title(), TITLE_FONT, TEXT);
        JLabel subtitleLabel = label(menuHeader.subtitle(), SUBTITLE_FONT, MUTED);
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
        divider.setBackground(DIVIDER);
        divider.setPreferredSize(new Dimension(WIDTH, 1));
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        JPanel spaced = new JPanel(new BorderLayout());
        spaced.setOpaque(false);
        spaced.setBorder(BorderFactory.createEmptyBorder(0, 4, 6, 4));
        spaced.add(divider, BorderLayout.CENTER);
        return spaced;
    }

    private JComponent row(TrayMenuItem item) {
        JLabel glyphLabel = label(item.glyph(), glyphFont, TEXT);
        glyphLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        JLabel textLabel = label(item.label(), ITEM_FONT, TEXT);
        HighlightBorder highlightBorder = new HighlightBorder(new Insets(9, 12, 9, 12), HIGHLIGHT);
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(highlightBorder);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        row.add(glyphLabel, BorderLayout.WEST);
        row.add(textLabel, BorderLayout.CENTER);
        TrayMenuRow menuRow = new TrayMenuRow(row, highlightBorder);
        row.addMouseListener(new RowMouseListener(menuRow, item));
        return row;
    }

    private JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text, SwingConstants.LEFT);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    private Font glyphFont() {
        List<String> installedFonts =
                List.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        String family = installedFonts.contains(GLYPH_FONT) ? GLYPH_FONT : FALLBACK_GLYPH_FONT;
        return new Font(family, Font.PLAIN, 15);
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

    private class RowMouseListener implements MouseListener {

        private final TrayMenuRow row;
        private final TrayMenuItem item;

        private RowMouseListener(TrayMenuRow row, TrayMenuItem item) {
            this.row = row;
            this.item = item;
        }

        @Override
        public void mouseEntered(MouseEvent event) {
            row.highlightBorder().highlight(true);
            row.panel().repaint();
        }

        @Override
        public void mouseExited(MouseEvent event) {
            row.highlightBorder().highlight(false);
            row.panel().repaint();
        }

        @Override
        public void mouseClicked(MouseEvent event) {
            hide();
            item.action().run();
        }

        @Override
        public void mousePressed(MouseEvent event) {}

        @Override
        public void mouseReleased(MouseEvent event) {}
    }
}
