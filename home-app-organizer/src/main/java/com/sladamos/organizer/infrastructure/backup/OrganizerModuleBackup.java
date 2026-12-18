package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.organizer.application.backup.OrganizerArchiveService;
import com.sladamos.organizer.application.backup.OrganizerBackupFile;
import org.springframework.stereotype.Component;

@Component
public class OrganizerModuleBackup implements ModuleBackup {

    private final OrganizerArchiveService organizerArchiveService;

    public OrganizerModuleBackup(OrganizerArchiveService organizerArchiveService) {
        this.organizerArchiveService = organizerArchiveService;
    }

    @Override
    public String moduleId() {
        return "organizer";
    }

    @Override
    public ModuleBackupFile create() {
        OrganizerBackupFile backup = organizerArchiveService.create();
        return new ModuleBackupFile(backup.name(), backup.content());
    }
}
