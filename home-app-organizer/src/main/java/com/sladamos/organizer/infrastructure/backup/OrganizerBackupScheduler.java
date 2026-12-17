package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.OrganizerBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrganizerBackupScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrganizerBackupScheduler.class);

    private final OrganizerBackupService organizerBackupService;

    public OrganizerBackupScheduler(OrganizerBackupService organizerBackupService) {
        this.organizerBackupService = organizerBackupService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${organizer.backup.cron}")
    public void backUp() {
        try {
            organizerBackupService.keepCurrent();
        } catch (RuntimeException exception) {
            log.error("The automatic backup of organizer failed", exception);
        }
    }
}
