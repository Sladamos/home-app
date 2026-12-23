package com.sladamos.core.backup.application;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.core.ModuleDescription;
import com.sladamos.core.module.ModuleCatalogService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Service;

@Service
public class WholeBackupService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final ModuleCatalogService moduleCatalogService;
    private final List<ModuleBackup> moduleBackups;
    private final Clock clock = Clock.systemDefaultZone();

    public WholeBackupService(ModuleCatalogService moduleCatalogService, List<ModuleBackup> moduleBackups) {
        this.moduleCatalogService = moduleCatalogService;
        this.moduleBackups = List.copyOf(moduleBackups);
    }

    public ModuleBackupFile create() {
        LocalDateTime now = LocalDateTime.now(clock);
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(content)) {
            for (ModuleDescription module : moduleCatalogService.installedModules()) {
                ModuleBackupFile file = backupOf(module.id());
                zip.putNextEntry(new ZipEntry(file.name()));
                zip.write(file.content());
                zip.closeEntry();
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return new ModuleBackupFile("homeapp-" + FILE_TIME.format(now) + ".zip", content.toByteArray());
    }

    private ModuleBackupFile backupOf(String moduleId) {
        ModuleBackup moduleBackup = moduleBackups.stream()
                .filter(candidate -> candidate.moduleId().equals(moduleId))
                .findFirst()
                .orElseThrow(() -> new IncompleteBackupException(moduleId, IncompleteBackupReason.OUTDATED, null));
        try {
            return moduleBackup.create();
        } catch (RuntimeException exception) {
            throw new IncompleteBackupException(moduleId, IncompleteBackupReason.FAILED, exception);
        }
    }
}
