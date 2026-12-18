package com.sladamos.finance.infrastructure.backup;

import com.sladamos.core.ModuleBackup;
import com.sladamos.core.ModuleBackupFile;
import com.sladamos.finance.application.backup.FinanceBackupFile;
import com.sladamos.finance.application.backup.FinanceBackupService;
import org.springframework.stereotype.Component;

@Component
public class FinanceModuleBackup implements ModuleBackup {

    private final FinanceBackupService financeBackupService;

    public FinanceModuleBackup(FinanceBackupService financeBackupService) {
        this.financeBackupService = financeBackupService;
    }

    @Override
    public String moduleId() {
        return "finance";
    }

    @Override
    public ModuleBackupFile create() {
        FinanceBackupFile backup = financeBackupService.create();
        return new ModuleBackupFile(backup.name(), backup.content());
    }
}
