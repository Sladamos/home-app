package com.sladamos.sport.application.backup;

public interface SportBackupFormat {

    byte[] write(SportBackup backup);

    SportBackup read(byte[] file);
}
