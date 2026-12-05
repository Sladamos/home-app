package com.sladamos.book.infrastructure;

import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.scanner.ScanSessionService;
import com.sladamos.book.infrastructure.backup.AutomaticBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookMaintenanceScheduler.class);

    private final AutomaticBackupService automaticBackupService;

    private final BookTrashService bookTrashService;

    private final ScanSessionService scanSessionService;

    public BookMaintenanceScheduler(
            AutomaticBackupService automaticBackupService,
            BookTrashService bookTrashService,
            ScanSessionService scanSessionService) {
        this.automaticBackupService = automaticBackupService;
        this.bookTrashService = bookTrashService;
        this.scanSessionService = scanSessionService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${books.maintenance.cron}")
    public void runMaintenance() {
        scanSessionService.closeExpiredSessions();
        try {
            automaticBackupService.createBackup();
        } catch (RuntimeException exception) {
            log.error("Automatic backup failed; the trash will be purged after the next successful backup", exception);
            return;
        }
        bookTrashService.purgeExpiredTrash();
    }
}
