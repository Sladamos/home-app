package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.application.backup.FinanceBackupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FinanceBackupScheduler {

    private static final Logger log = LoggerFactory.getLogger(FinanceBackupScheduler.class);

    private final FinanceBackupService financeBackupService;

    public FinanceBackupScheduler(FinanceBackupService financeBackupService) {
        this.financeBackupService = financeBackupService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${finance.backup.cron}")
    public void backUp() {
        try {
            financeBackupService.keepCurrent();
        } catch (RuntimeException exception) {
            log.error("The automatic backup of finance failed", exception);
        }
    }
}
