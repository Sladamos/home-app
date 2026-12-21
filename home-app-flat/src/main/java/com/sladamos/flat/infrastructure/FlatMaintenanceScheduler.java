package com.sladamos.flat.infrastructure;

import com.sladamos.flat.application.backup.FlatBackupService;
import com.sladamos.flat.application.flat.FlatTrashService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FlatMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(FlatMaintenanceScheduler.class);

    private final FlatBackupService flatBackupService;
    private final FlatTrashService flatTrashService;

    public FlatMaintenanceScheduler(FlatBackupService flatBackupService, FlatTrashService flatTrashService) {
        this.flatBackupService = flatBackupService;
        this.flatTrashService = flatTrashService;
    }

    @Async
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${flat.backup.cron}")
    public void runMaintenance() {
        try {
            flatBackupService.keepWithoutPhotos();
            flatTrashService.purgeExpired();
        } catch (RuntimeException exception) {
            log.error("The backup of flats failed; the trash will be purged after the next one", exception);
        }
    }
}
