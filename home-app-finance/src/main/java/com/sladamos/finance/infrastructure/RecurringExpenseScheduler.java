package com.sladamos.finance.infrastructure;

import com.sladamos.finance.application.recurring.FinanceRecurringExpenseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RecurringExpenseScheduler {

    private static final Logger log = LoggerFactory.getLogger(RecurringExpenseScheduler.class);

    private final FinanceRecurringExpenseService financeRecurringExpenseService;

    public RecurringExpenseScheduler(FinanceRecurringExpenseService financeRecurringExpenseService) {
        this.financeRecurringExpenseService = financeRecurringExpenseService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${finance.recurring.cron}")
    public void bookDue() {
        try {
            financeRecurringExpenseService.bookDue();
        } catch (RuntimeException exception) {
            log.error("Booking recurring expenses failed", exception);
        }
    }
}
