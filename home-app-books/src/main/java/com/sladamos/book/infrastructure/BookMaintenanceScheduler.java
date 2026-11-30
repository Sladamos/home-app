package com.sladamos.book.infrastructure;

import com.sladamos.book.application.trash.BookTrashService;
import com.sladamos.book.infrastructure.backup.AutomaticBackupService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookMaintenanceScheduler {

    private final AutomaticBackupService automaticBackupService;

    private final BookTrashService bookTrashService;

    public BookMaintenanceScheduler(AutomaticBackupService automaticBackupService, BookTrashService bookTrashService) {
        this.automaticBackupService = automaticBackupService;
        this.bookTrashService = bookTrashService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${books.maintenance.cron}")
    public void runMaintenance() {
        automaticBackupService.createBackup();
        bookTrashService.purgeExpiredTrash();
    }
}
