package com.sladamos.launcher;

import java.awt.AWTException;
import java.awt.Desktop;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.IntStream;
import javax.swing.JOptionPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TrayDesktopShell implements DesktopShell {

    private static final Logger log = LoggerFactory.getLogger(TrayDesktopShell.class);
    private static final int SPLASH_STATUS_COUNT = 5;

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final StartupSplash startupSplash = new StartupSplash();

    @Override
    public void starting() {
        List<String> statuses = startingStatuses();
        startupSplash.show(statuses);
    }

    @Override
    public void welcome(RunningApplication runningApplication) {
        showTray(runningApplication);
        open(runningApplication.address());
    }

    @Override
    public void open(URI address) {
        startupSplash.close();
        if (!Desktop.isDesktopSupported()) {
            log.warn("No desktop browser available; open {} yourself", address);
            return;
        }
        try {
            Desktop.getDesktop().browse(address);
        } catch (IOException exception) {
            log.warn("Could not open the browser at {}", address, exception);
        }
    }

    @Override
    public void startFailed() {
        startupSplash.close();
        JOptionPane.showMessageDialog(
                null,
                texts.getString("start.failed.text"),
                texts.getString("start.failed.title"),
                JOptionPane.ERROR_MESSAGE);
    }

    private List<String> startingStatuses() {
        return IntStream.rangeClosed(1, SPLASH_STATUS_COUNT)
                .mapToObj(number -> texts.getString("splash.status." + number))
                .toList();
    }

    private void showTray(RunningApplication runningApplication) {
        if (!SystemTray.isSupported()) {
            log.warn("No system tray available; HomeApp keeps running in the background");
            return;
        }
        PopupMenu menu = menu(runningApplication);
        TrayIcon trayIcon = new TrayIcon(hamsterIcon(), texts.getString("tray.tooltip"), menu);
        trayIcon.setImageAutoSize(true);
        trayIcon.addActionListener(event -> open(runningApplication.address()));
        try {
            SystemTray.getSystemTray().add(trayIcon);
            showHint(trayIcon);
        } catch (AWTException exception) {
            log.warn("Could not add HomeApp to the system tray", exception);
        }
    }

    private void showHint(TrayIcon trayIcon) {
        trayIcon.displayMessage(
                texts.getString("tray.hint.title"), texts.getString("tray.hint.text"), TrayIcon.MessageType.INFO);
    }

    private PopupMenu menu(RunningApplication runningApplication) {
        MenuItem openItem = new MenuItem(texts.getString("tray.open"));
        openItem.addActionListener(event -> open(runningApplication.address()));
        MenuItem closeItem = new MenuItem(texts.getString("tray.close"));
        closeItem.addActionListener(event -> runningApplication.close());
        PopupMenu menu = new PopupMenu();
        menu.add(openItem);
        menu.addSeparator();
        menu.add(closeItem);
        return menu;
    }

    private Image hamsterIcon() {
        URL iconLocation = getClass().getResource("/hamster.png");
        return Toolkit.getDefaultToolkit().getImage(iconLocation);
    }
}
