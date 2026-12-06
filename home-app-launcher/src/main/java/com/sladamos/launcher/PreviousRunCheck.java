package com.sladamos.launcher;

import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

public class PreviousRunCheck implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PreviousRunCheck.class);

    private final RunMarker runMarker;
    private final CrashReports crashReports;
    private final ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "run-heartbeat");
        thread.setDaemon(true);
        return thread;
    });

    public PreviousRunCheck(RunMarker runMarker, CrashReports crashReports) {
        this.runMarker = runMarker;
        this.crashReports = crashReports;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        try {
            reportPreviousRun();
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not check how the previous run ended", failure);
        }
    }

    public void reportPreviousRun() {
        Optional<String> unfinishedRun = runMarker.unfinishedRun();
        Optional<FileTime> lastSeenAlive = runMarker.lastSeenAlive();
        unfinishedRun.ifPresent(run -> LOGGER.error(
                "The previous run ({}) ended without closing, last seen alive at {}",
                run,
                lastSeenAlive.map(this::localTime).orElse("unknown")));
        List<CrashReport> reports = crashReports.collect();
        reports.forEach(report -> LOGGER.error("Java crashed, report {}:\n{}", report.name(), report.content()));
        long pid = ProcessHandle.current().pid();
        runMarker.mark("PID " + pid + " started " + LocalDateTime.now());
        heartbeat.scheduleAtFixedRate(this::markStillAlive, 1, 1, TimeUnit.MINUTES);
    }

    private void markStillAlive() {
        try {
            runMarker.stillAlive();
        } catch (RuntimeException failure) {
            LOGGER.warn("Could not mark HomeApp as still running", failure);
        }
    }

    private String localTime(FileTime time) {
        LocalDateTime localTime = LocalDateTime.ofInstant(time.toInstant(), ZoneId.systemDefault());
        return localTime.truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
