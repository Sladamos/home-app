package com.sladamos.launcher;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.SplashScreen;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class StartupSplash {

    private static final int FRAME_MILLIS = 16;
    private static final int FRAMES_PER_STATUS = 150;
    private static final int STATUS_LEFT = 304;
    private static final int STATUS_BASELINE = 220;
    private static final int CARD_LEFT = 28;
    private static final int CARD_TOP = 28;
    private static final int CARD_WIDTH = 560;
    private static final int CARD_HEIGHT = 320;
    private static final int CARD_CORNER = 48;
    private static final int BAR_HEIGHT = 5;
    private static final int RUNNER_WIDTH = 170;
    private static final int RUNNER_STEP = 6;
    private static final Color STATUS_COLOR = new Color(0xe9, 0xdd, 0xff);
    private static final Color RUNNER_COLOR = new Color(0xc4, 0xb5, 0xfd);
    private static final Font STATUS_FONT = new Font("Segoe UI", Font.PLAIN, 18);
    private static final RoundRectangle2D CARD =
            new RoundRectangle2D.Float(CARD_LEFT, CARD_TOP, CARD_WIDTH, CARD_HEIGHT, CARD_CORNER, CARD_CORNER);

    private final ScheduledExecutorService animation = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "startup-splash");
        thread.setDaemon(true);
        return thread;
    });
    private Optional<SplashScreen> splashScreen = Optional.empty();
    private List<String> statuses = List.of();
    private int frame;

    public synchronized void show(List<String> startingStatuses) {
        statuses = startingStatuses;
        splashScreen = Optional.ofNullable(SplashScreen.getSplashScreen());
        splashScreen.ifPresent(
                screen -> animation.scheduleAtFixedRate(this::drawFrame, 0, FRAME_MILLIS, TimeUnit.MILLISECONDS));
    }

    public synchronized void close() {
        animation.shutdownNow();
        splashScreen.filter(SplashScreen::isVisible).ifPresent(SplashScreen::close);
        splashScreen = Optional.empty();
    }

    private synchronized void drawFrame() {
        splashScreen.filter(SplashScreen::isVisible).ifPresent(this::draw);
        frame++;
    }

    private void draw(SplashScreen screen) {
        Dimension size = screen.getSize();
        Graphics2D graphics = screen.createGraphics();
        graphics.setComposite(AlphaComposite.Clear);
        graphics.fillRect(0, 0, size.width, size.height);
        graphics.setPaintMode();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setColor(STATUS_COLOR);
        graphics.setFont(STATUS_FONT);
        graphics.drawString(currentStatus(), STATUS_LEFT, STATUS_BASELINE);
        drawRunner(graphics);
        graphics.dispose();
        screen.update();
    }

    private String currentStatus() {
        int statusIndex = (frame / FRAMES_PER_STATUS) % statuses.size();
        return statuses.get(statusIndex);
    }

    private void drawRunner(Graphics2D graphics) {
        int travel = CARD_WIDTH + RUNNER_WIDTH;
        int runnerLeft = CARD_LEFT - RUNNER_WIDTH + (frame * RUNNER_STEP) % travel;
        int barTop = CARD_TOP + CARD_HEIGHT - BAR_HEIGHT;
        graphics.setClip(CARD);
        graphics.setColor(RUNNER_COLOR);
        graphics.fillRect(runnerLeft, barTop, RUNNER_WIDTH, BAR_HEIGHT);
        graphics.setClip(null);
    }
}
