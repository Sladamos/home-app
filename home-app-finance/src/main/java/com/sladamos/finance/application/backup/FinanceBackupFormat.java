package com.sladamos.finance.application.backup;

public interface FinanceBackupFormat {

    byte[] write(FinanceBackup backup);

    FinanceBackup read(byte[] file);
}
