package com.sladamos.trips.infrastructure.backup;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.trips.application.backup.TripsBackupFile;
import com.sladamos.trips.application.backup.TripsBackupService;
import org.springframework.stereotype.Component;

@Component
public class TripsModuleBackup implements ModuleBackup {

    private final TripsBackupService tripsBackupService;

    public TripsModuleBackup(TripsBackupService tripsBackupService) {
        this.tripsBackupService = tripsBackupService;
    }

    @Override
    public String moduleId() {
        return "trips";
    }

    @Override
    public ModuleBackupFile create() {
        TripsBackupFile backup = tripsBackupService.create();
        return new ModuleBackupFile(backup.name(), backup.content());
    }
}
