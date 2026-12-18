package com.sladamos.organizer.infrastructure.reminder;

import com.sladamos.organizer.application.reminder.OrganizerReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrganizerReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrganizerReminderScheduler.class);

    private final OrganizerReminderService organizerReminderService;

    public OrganizerReminderScheduler(OrganizerReminderService organizerReminderService) {
        this.organizerReminderService = organizerReminderService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void remindAtStart() {
        run(organizerReminderService::remindAtStart);
    }

    @Scheduled(cron = "${organizer.reminders.cron}")
    public void remind() {
        run(organizerReminderService::remindNow);
    }

    private void run(Runnable reminders) {
        try {
            reminders.run();
        } catch (RuntimeException exception) {
            log.error("Could not show the reminders of the organizer", exception);
        }
    }
}
