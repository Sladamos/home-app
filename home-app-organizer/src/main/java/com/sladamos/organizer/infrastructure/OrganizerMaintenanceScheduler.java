package com.sladamos.organizer.infrastructure;

import com.sladamos.organizer.application.backup.OrganizerBackupService;
import com.sladamos.organizer.application.checklist.OrganizerChecklistTrashService;
import com.sladamos.organizer.application.equipment.OrganizerEquipmentTrashService;
import com.sladamos.organizer.application.task.OrganizerHistoryService;
import com.sladamos.organizer.application.task.OrganizerTrashService;
import com.sladamos.organizer.application.warranty.OrganizerWarrantyTrashService;
import com.sladamos.organizer.domain.exception.OrganizerStorageException;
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
    private final OrganizerHistoryService organizerHistoryService;
    private final OrganizerWarrantyTrashService organizerWarrantyTrashService;
    private final OrganizerEquipmentTrashService organizerEquipmentTrashService;
    private final OrganizerNoteMaintenance organizerNoteMaintenance;
    private final OrganizerChecklistTrashService organizerChecklistTrashService;

    public OrganizerMaintenanceScheduler(
            OrganizerBackupService organizerBackupService,
            OrganizerTrashService organizerTrashService,
            OrganizerHistoryService organizerHistoryService,
            OrganizerWarrantyTrashService organizerWarrantyTrashService,
            OrganizerEquipmentTrashService organizerEquipmentTrashService,
            OrganizerNoteMaintenance organizerNoteMaintenance,
            OrganizerChecklistTrashService organizerChecklistTrashService) {
        this.organizerBackupService = organizerBackupService;
        this.organizerTrashService = organizerTrashService;
        this.organizerHistoryService = organizerHistoryService;
        this.organizerWarrantyTrashService = organizerWarrantyTrashService;
        this.organizerEquipmentTrashService = organizerEquipmentTrashService;
        this.organizerNoteMaintenance = organizerNoteMaintenance;
        this.organizerChecklistTrashService = organizerChecklistTrashService;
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
        organizerHistoryService.purgeForgotten();
        organizerNoteMaintenance.purge();
        organizerChecklistTrashService.purgeExpired();
        purgeWarranties();
        purgeEquipment();
    }

    private void purgeWarranties() {
        try {
            organizerWarrantyTrashService.purgeExpired();
        } catch (OrganizerStorageException exception) {
            log.warn("The files of old warranties wait in the trash until their storage answers", exception);
        }
    }

    private void purgeEquipment() {
        try {
            organizerEquipmentTrashService.purgeExpired();
        } catch (OrganizerStorageException exception) {
            log.warn("The files of old equipment wait in the trash until their storage answers", exception);
        }
    }
}
