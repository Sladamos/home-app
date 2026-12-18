package com.sladamos.core.backup;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class TestBackups {

    @Bean
    public ModuleBackup financeBackup() {
        return backupOf("finance", "finance-20261218-120000.json");
    }

    @Bean
    public ModuleBackup libraryBackup() {
        return backupOf("books", "books-20261218-120000.zip");
    }

    private ModuleBackup backupOf(String moduleId, String fileName) {
        byte[] content = ("everything in " + moduleId).getBytes(StandardCharsets.UTF_8);
        return new ModuleBackup() {

            @Override
            public String moduleId() {
                return moduleId;
            }

            @Override
            public ModuleBackupFile create() {
                return new ModuleBackupFile(fileName, content);
            }
        };
    }
}
