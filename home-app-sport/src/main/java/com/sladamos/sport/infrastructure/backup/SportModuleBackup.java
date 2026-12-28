package com.sladamos.sport.infrastructure.backup;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.sport.application.backup.SportBackupFile;
import com.sladamos.sport.application.backup.SportBackupService;
import org.springframework.stereotype.Component;

@Component
public class SportModuleBackup implements ModuleBackup {

    private final SportBackupService sportBackupService;

    public SportModuleBackup(SportBackupService sportBackupService) {
        this.sportBackupService = sportBackupService;
    }

    @Override
    public String moduleId() {
        return "sport";
    }

    @Override
    public ModuleBackupFile create() {
        SportBackupFile backup = sportBackupService.create();
        return new ModuleBackupFile(backup.name(), backup.content());
    }
}
