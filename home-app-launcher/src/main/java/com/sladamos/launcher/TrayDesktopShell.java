package com.sladamos.launcher;

import java.awt.AWTException;
import java.awt.Desktop;
import java.awt.Image;
import java.awt.Point;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.IntStream;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TrayDesktopShell implements DesktopShell {

    private static final Logger log = LoggerFactory.getLogger(TrayDesktopShell.class);
    private static final int SPLASH_STATUS_COUNT = 5;
    private static final String OPEN_GLYPH = "";
    private static final String CLOSE_GLYPH = "";

    private static final URI SUPABASE_DASHBOARD = URI.create("https://supabase.com/dashboard/projects");

    private final ResourceBundle texts = ResourceBundle.getBundle("launcher");
    private final StartupSplash startupSplash = new StartupSplash();
    private final HomeAppFolder homeAppFolder;

    public TrayDesktopShell(HomeAppFolder homeAppFolder) {
        this.homeAppFolder = homeAppFolder;
    }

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
    public FailureAnswer startFailed(StartFailureReason reason) {
        startupSplash.close();
        StartFailureView view =
                switch (reason) {
                    case CLOUD_UNREACHABLE -> cloudUnreachableView();
                    case UNKNOWN -> unknownFailureView();
                };
        StartFailureWindow startFailureWindow = new StartFailureWindow(view);
        return startFailureWindow.showAndWait();
    }

    private StartFailureView cloudUnreachableView() {
        StartFailureTexts failureTexts =
                new StartFailureTexts(texts.getString("start.cloud.title"), texts.getString("start.cloud.text"));
        List<FailureHelp> helps = List.of(
                new FailureHelp(texts.getString("start.cloud.dashboard"), () -> open(SUPABASE_DASHBOARD)),
                new FailureHelp(texts.getString("start.failed.logs"), this::showLogs));
        List<AnswerButton> answers = List.of(
                new AnswerButton(FailureAnswer.CLOSE, texts.getString("start.failed.close")),
                new AnswerButton(FailureAnswer.TRY_AGAIN, texts.getString("start.cloud.tryAgain")));
        return new StartFailureView(failureTexts, helps, answers);
    }

    private StartFailureView unknownFailureView() {
        StartFailureTexts failureTexts =
                new StartFailureTexts(texts.getString("start.failed.title"), texts.getString("start.failed.text"));
        List<FailureHelp> helps = List.of(new FailureHelp(texts.getString("start.failed.logs"), this::showLogs));
        List<AnswerButton> answers =
                List.of(new AnswerButton(FailureAnswer.CLOSE, texts.getString("start.failed.close")));
        return new StartFailureView(failureTexts, helps, answers);
    }

    private void showLogs() {
        Path logFolder = homeAppFolder.logFolder();
        try {
            Files.createDirectories(logFolder);
            Desktop.getDesktop().open(logFolder.toFile());
        } catch (IOException exception) {
            log.warn("Could not open the log folder {}", logFolder, exception);
        }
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
        SwingUtilities.invokeLater(() -> addTrayIcon(runningApplication));
    }

    private void addTrayIcon(RunningApplication runningApplication) {
        Image hamster = hamsterIcon();
        TrayMenu trayMenu = trayMenu(hamster, runningApplication);
        TrayIcon trayIcon = new TrayIcon(hamster, texts.getString("tray.tooltip"));
        trayIcon.setImageAutoSize(true);
        trayIcon.addMouseListener(new TrayIconClicks(trayMenu, runningApplication));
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

    private TrayMenu trayMenu(Image hamster, RunningApplication runningApplication) {
        TrayMenuHeader menuHeader =
                new TrayMenuHeader(hamster, texts.getString("tray.tooltip"), texts.getString("tray.menu.subtitle"));
        TrayMenuItem openItem =
                new TrayMenuItem(OPEN_GLYPH, texts.getString("tray.open"), () -> open(runningApplication.address()));
        TrayMenuItem closeItem =
                new TrayMenuItem(CLOSE_GLYPH, texts.getString("tray.close"), runningApplication::close);
        return new TrayMenu(menuHeader, List.of(openItem, closeItem));
    }

    private Image hamsterIcon() {
        URL iconLocation = getClass().getResource("/hamster.png");
        return Toolkit.getDefaultToolkit().getImage(iconLocation);
    }

    private class TrayIconClicks implements MouseListener {

        private final TrayMenu trayMenu;
        private final RunningApplication runningApplication;

        private TrayIconClicks(TrayMenu trayMenu, RunningApplication runningApplication) {
            this.trayMenu = trayMenu;
            this.runningApplication = runningApplication;
        }

        @Override
        public void mouseClicked(MouseEvent event) {
            if (event.getButton() == MouseEvent.BUTTON1) {
                open(runningApplication.address());
            }
        }

        @Override
        public void mouseReleased(MouseEvent event) {
            if (event.getButton() == MouseEvent.BUTTON3) {
                Point cursor = new Point(event.getX(), event.getY());
                trayMenu.showAt(cursor);
            }
        }

        @Override
        public void mousePressed(MouseEvent event) {}

        @Override
        public void mouseEntered(MouseEvent event) {}

        @Override
        public void mouseExited(MouseEvent event) {}
    }
}
