package com.sladamos.organizer.infrastructure;

import com.sladamos.organizer.application.backup.OrganizerBackupService;
import com.sladamos.organizer.application.task.OrganizerTrashService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrganizerMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrganizerMaintenanceScheduler.class);

    private final OrganizerBackupService organizerBackupService;
    private final OrganizerTrashService organizerTrashService;

    public OrganizerMaintenanceScheduler(
            OrganizerBackupService organizerBackupService, OrganizerTrashService organizerTrashService) {
        this.organizerBackupService = organizerBackupService;
        this.organizerTrashService = organizerTrashService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${organizer.backup.cron}")
    public void runMaintenance() {
        try {
            organizerBackupService.keepCurrent();
        } catch (RuntimeException exception) {
            log.error("The backup of organizer failed; the trash will be purged after the next one", exception);
            return;
        }
        organizerTrashService.purgeExpired();
    }
}
