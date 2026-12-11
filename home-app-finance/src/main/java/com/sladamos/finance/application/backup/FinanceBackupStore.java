package com.sladamos.finance.application.backup;

public interface FinanceBackupStore {

    void keep(FinanceBackupFile backup);
}
