package com.sladamos.sport.infrastructure;

import com.sladamos.sport.application.backup.SportBackupService;
import com.sladamos.sport.application.gym.SportWorkoutTrashService;
import com.sladamos.sport.application.health.SportBloodPressureTrashService;
import com.sladamos.sport.application.health.SportWeightTrashService;
import com.sladamos.sport.application.sailing.SportCruiseTrashService;
import com.sladamos.sport.application.swim.SportSwimTrashService;
import com.sladamos.sport.application.trail.SportTrailMaintenanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SportMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(SportMaintenanceScheduler.class);

    private final SportBackupService sportBackupService;
    private final SportSwimTrashService sportSwimTrashService;
    private final SportWeightTrashService sportWeightTrashService;
    private final SportBloodPressureTrashService sportBloodPressureTrashService;
    private final SportWorkoutTrashService sportWorkoutTrashService;
    private final SportTrailMaintenanceService sportTrailMaintenanceService;
    private final SportCruiseTrashService sportCruiseTrashService;

    public SportMaintenanceScheduler(
            SportBackupService sportBackupService,
            SportSwimTrashService sportSwimTrashService,
            SportWeightTrashService sportWeightTrashService,
            SportBloodPressureTrashService sportBloodPressureTrashService,
            SportWorkoutTrashService sportWorkoutTrashService,
            SportTrailMaintenanceService sportTrailMaintenanceService,
            SportCruiseTrashService sportCruiseTrashService) {
        this.sportBackupService = sportBackupService;
        this.sportSwimTrashService = sportSwimTrashService;
        this.sportWeightTrashService = sportWeightTrashService;
        this.sportBloodPressureTrashService = sportBloodPressureTrashService;
        this.sportWorkoutTrashService = sportWorkoutTrashService;
        this.sportTrailMaintenanceService = sportTrailMaintenanceService;
        this.sportCruiseTrashService = sportCruiseTrashService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "${sport.backup.cron}")
    public void runMaintenance() {
        try {
            sportBackupService.keepCurrent();
        } catch (RuntimeException exception) {
            log.error("The backup of sport failed; the trash will be purged after the next one", exception);
            return;
        }
        sportSwimTrashService.purgeExpired();
        sportWeightTrashService.purgeExpired();
        sportBloodPressureTrashService.purgeExpired();
        sportWorkoutTrashService.purgeExpired();
        sportTrailMaintenanceService.tidy();
        sportCruiseTrashService.purgeExpired();
    }
}
