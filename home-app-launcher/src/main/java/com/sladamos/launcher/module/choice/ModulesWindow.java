package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import com.sladamos.launcher.HamsterImage;
import com.sladamos.launcher.HighlightColors;
import com.sladamos.launcher.setup.QuestionWindow;
import com.sladamos.launcher.setup.SetupLook;
import com.sladamos.launcher.setup.SetupPage;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowListener;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.WindowConstants;

public class ModulesWindow {

    private static final int CORNER = 18;
    private static final int WIDTH = 480;

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final SetupLook setupLook = new SetupLook();
    private final HamsterImage hamsterImage = new HamsterImage();
    private final QuestionWindow questionWindow = new QuestionWindow(texts, "modules.leave");
    private final JDialog dialog = new JDialog();
    private final JPanel pageHolder = setupLook.transparent(new BorderLayout());
    private final ModuleChoicePage moduleChoicePage;
    private final Runnable restartNow;

    public ModulesWindow(ModuleChoiceService moduleChoiceService, Runnable restartNow) {
        this.moduleChoicePage = new ModuleChoicePage(moduleChoiceService);
        this.restartNow = restartNow;
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(20, 24, 18, 24)));
        content.add(pageHolder, BorderLayout.CENTER);
        dialog.setUndecorated(true);
        dialog.setTitle(texts.getString("modules.title"));
        dialog.setIconImage(hamsterImage.full());
        dialog.setContentPane(content);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialog.addWindowListener(new CloseAsks());
        dialog.getRootPane()
                .registerKeyboardAction(
                        event -> askToClose(),
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    public void show() {
        List<JComponent> buttons = List.of(
                button("modules.cancel", DesktopButtons.QUIET, this::askToClose),
                button("modules.save", DesktopButtons.ACCENT, this::save));
        showPage(new SetupPage(
                texts.getString("modules.title"),
                texts.getString("modules.subtitle"),
                moduleChoicePage.body(),
                setupLook.footer(moduleChoicePage.status(), buttons)));
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
        moduleChoicePage.load(this::resize);
    }

    private void save() {
        if (!moduleChoicePage.hasChanges()) {
            dialog.dispose();
            return;
        }
        moduleChoicePage.save(this::saved, this::resize);
    }

    private void saved() {
        JLabel status = new JLabel();
        List<JComponent> buttons = List.of(
                button("update.later", DesktopButtons.QUIET, dialog::dispose),
                button("update.restartNow", DesktopButtons.ACCENT, () -> {
                    dialog.dispose();
                    restartNow.run();
                }));
        showPage(new SetupPage(
                texts.getString("modules.title"),
                texts.getString("modules.saved"),
                setupLook.transparent(new BorderLayout()),
                setupLook.footer(status, buttons)));
    }

    private void askToClose() {
        if (!moduleChoicePage.hasChanges() || questionWindow.asksToLeave(dialog)) {
            dialog.dispose();
        }
    }

    private void showPage(SetupPage setupPage) {
        setupPage.body().setOpaque(false);
        pageHolder.removeAll();
        pageHolder.add(setupLook.panelOf(setupPage), BorderLayout.CENTER);
        resize();
        pageHolder.repaint();
    }

    private void resize() {
        Point topLeft = dialog.isVisible() ? dialog.getLocation() : null;
        dialog.pack();
        Dimension packed = dialog.getSize();
        Dimension size = new Dimension(Math.max(WIDTH, packed.width), packed.height);
        dialog.setSize(size);
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        if (topLeft != null) {
            dialog.setLocation(topLeft);
        }
    }

    private JComponent button(String textKey, HighlightColors colors, Runnable onClick) {
        return desktopButtons.button(texts.getString(textKey), colors, onClick);
    }

    private class CloseAsks implements WindowListener {

        @Override
        public void windowClosing(WindowEvent event) {
            askToClose();
        }

        @Override
        public void windowOpened(WindowEvent event) {}

        @Override
        public void windowClosed(WindowEvent event) {}

        @Override
        public void windowIconified(WindowEvent event) {}

        @Override
        public void windowDeiconified(WindowEvent event) {}

        @Override
        public void windowActivated(WindowEvent event) {}

        @Override
        public void windowDeactivated(WindowEvent event) {}
    }
}
