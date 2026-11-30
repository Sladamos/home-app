package com.sladamos.book.infrastructure;

import com.sladamos.book.application.BookCatalogService;
import com.sladamos.book.infrastructure.backup.AutomaticBackupService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookMaintenanceScheduler {

    private final AutomaticBackupService automaticBackupService;

    private final BookCatalogService bookCatalogService;

    public BookMaintenanceScheduler(
            AutomaticBackupService automaticBackupService, BookCatalogService bookCatalogService) {
        this.automaticBackupService = automaticBackupService;
        this.bookCatalogService = bookCatalogService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${books.maintenance.cron}")
    public void runMaintenance() {
        automaticBackupService.createBackup();
        bookCatalogService.purgeExpiredTrash();
    }
}
