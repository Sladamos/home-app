package com.sladamos.launcher.update;

import com.sladamos.launcher.DesktopButtons;
import com.sladamos.launcher.DesktopPalette;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public class UpdateWindow {

    private static final int CORNER = 18;
    private static final int LOGO_SIZE = 40;

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final DesktopButtons desktopButtons = new DesktopButtons();
    private final JDialog dialog = new JDialog((Dialog) null, false);
    private final JLabel title = desktopButtons.label("", DesktopPalette.TITLE_FONT);
    private final JLabel body = desktopButtons.label("", DesktopPalette.BODY_FONT);
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private int shownPercent = -1;

    public UpdateWindow() {
        JLabel logo = new JLabel(new ImageIcon(hamster()));
        logo.setVerticalAlignment(SwingConstants.TOP);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        body.setForeground(DesktopPalette.MUTED);
        JPanel message = new JPanel(new BorderLayout());
        message.setOpaque(false);
        message.add(title, BorderLayout.NORTH);
        message.add(body, BorderLayout.CENTER);
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DesktopPalette.SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DesktopPalette.OUTLINE),
                BorderFactory.createEmptyBorder(22, 22, 18, 22)));
        content.add(logo, BorderLayout.WEST);
        content.add(message, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setUndecorated(true);
        dialog.setContentPane(content);
    }

    public void offer(UpdateOfferView view, UpdateChoices choices) {
        String newVersion = view.release().version().text();
        String installedVersion = view.installedVersion().text();
        dialog.setTitle(MessageFormat.format(texts.getString("update.title"), newVersion));
        title.setText(MessageFormat.format(texts.getString("update.title"), newVersion));
        body.setText(desktopButtons.wrapped(
                MessageFormat.format(texts.getString("update.text"), installedVersion, view.installerMegabytes())));
        buttons.removeAll();
        buttons.add(desktopButtons.button(
                texts.getString("update.whatsNew"), DesktopButtons.QUIET, choices::showReleasePage));
        buttons.add(desktopButtons.button(texts.getString("update.later"), DesktopButtons.QUIET, dialog::dispose));
        buttons.add(desktopButtons.button(texts.getString("update.install"), DesktopButtons.ACCENT, choices::install));
        showResized();
    }

    public void startDownload(Runnable cancel) {
        shownPercent = 0;
        body.setText(desktopButtons.wrapped(MessageFormat.format(texts.getString("update.downloading"), 0)));
        buttons.removeAll();
        buttons.add(desktopButtons.button(texts.getString("update.cancel"), DesktopButtons.QUIET, () -> {
            cancel.run();
            dialog.dispose();
        }));
        showResized();
    }

    public void downloading(int percent) {
        if (percent == shownPercent) {
            return;
        }
        shownPercent = percent;
        body.setText(desktopButtons.wrapped(MessageFormat.format(texts.getString("update.downloading"), percent)));
    }

    public void ready(AppVersion version, Runnable installNow) {
        body.setText(desktopButtons.wrapped(MessageFormat.format(texts.getString("update.ready"), version.text())));
        buttons.removeAll();
        buttons.add(desktopButtons.button(texts.getString("update.later"), DesktopButtons.QUIET, dialog::dispose));
        buttons.add(desktopButtons.button(texts.getString("update.installNow"), DesktopButtons.ACCENT, installNow));
        showResized();
    }

    public void installing() {
        body.setText(desktopButtons.wrapped(texts.getString("update.installing")));
        buttons.removeAll();
        showResized();
    }

    public void failed() {
        body.setText(desktopButtons.wrapped(texts.getString("update.failed")));
        buttons.removeAll();
        buttons.add(desktopButtons.button(texts.getString("update.close"), DesktopButtons.ACCENT, dialog::dispose));
        showResized();
    }

    private void showResized() {
        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setShape(new RoundRectangle2D.Float(0, 0, size.width, size.height, CORNER, CORNER));
        if (!dialog.isVisible()) {
            dialog.setLocationRelativeTo(null);
            dialog.setVisible(true);
        }
        dialog.toFront();
    }

    private Image hamster() {
        URL iconLocation = getClass().getResource("/hamster.png");
        Image image = Toolkit.getDefaultToolkit().getImage(iconLocation);
        return image.getScaledInstance(LOGO_SIZE, LOGO_SIZE, Image.SCALE_SMOOTH);
    }
}
