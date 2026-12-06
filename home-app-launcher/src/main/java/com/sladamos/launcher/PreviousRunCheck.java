package com.sladamos.launcher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

public class PreviousRunCheck implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PreviousRunCheck.class);

    private final RunMarker runMarker;
    private final CrashReports crashReports;

    public PreviousRunCheck(RunMarker runMarker, CrashReports crashReports) {
        this.runMarker = runMarker;
        this.crashReports = crashReports;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        reportPreviousRun();
    }

    public void reportPreviousRun() {
        Optional<String> unfinishedRun = runMarker.unfinishedRun();
        unfinishedRun.ifPresent(run -> LOGGER.error("The previous run ({}) ended without closing", run));
        List<CrashReport> reports = crashReports.collect();
        reports.forEach(report -> LOGGER.error("Java crashed, report {}:\n{}", report.name(), report.content()));
        long pid = ProcessHandle.current().pid();
        runMarker.mark("PID " + pid + " started " + LocalDateTime.now());
    }
}
