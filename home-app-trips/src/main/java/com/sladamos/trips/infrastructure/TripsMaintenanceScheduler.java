package com.sladamos.trips.infrastructure;

import com.sladamos.trips.application.backup.TripsBackupService;
import com.sladamos.trips.application.person.TripsPeopleService;
import com.sladamos.trips.application.trash.TripsTrashService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TripsMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(TripsMaintenanceScheduler.class);

    private final TripsBackupService tripsBackupService;
    private final TripsTrashService tripsTrashService;
    private final TripsPeopleService tripsPeopleService;

    public TripsMaintenanceScheduler(
            TripsBackupService tripsBackupService,
            TripsTrashService tripsTrashService,
            TripsPeopleService tripsPeopleService) {
        this.tripsBackupService = tripsBackupService;
        this.tripsTrashService = tripsTrashService;
        this.tripsPeopleService = tripsPeopleService;
    }

    @Async
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${trips.backup.cron}")
    public void runMaintenance() {
        try {
            tripsBackupService.keepDaily();
            tripsTrashService.purgeExpired();
        } catch (RuntimeException exception) {
            log.error("The backup of trips failed; the trash will be purged after the next one", exception);
        }
    }

    @Scheduled(cron = "${trips.people.cron}")
    public void refreshPeople() {
        try {
            tripsPeopleService.refresh();
        } catch (RuntimeException exception) {
            log.warn("The people of trips were not refreshed: {}", exception.getMessage());
        }
    }
}
