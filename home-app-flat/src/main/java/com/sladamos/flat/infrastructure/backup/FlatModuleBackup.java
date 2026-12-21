package com.sladamos.flat.infrastructure.backup;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.flat.application.backup.FlatBackupFile;
import com.sladamos.flat.application.backup.FlatBackupService;
import org.springframework.stereotype.Component;

@Component
public class FlatModuleBackup implements ModuleBackup {

    private final FlatBackupService flatBackupService;

    public FlatModuleBackup(FlatBackupService flatBackupService) {
        this.flatBackupService = flatBackupService;
    }

    @Override
    public String moduleId() {
        return "flat";
    }

    @Override
    public ModuleBackupFile create() {
        FlatBackupFile backup = flatBackupService.create();
        return new ModuleBackupFile(backup.name(), backup.content());
    }
}
