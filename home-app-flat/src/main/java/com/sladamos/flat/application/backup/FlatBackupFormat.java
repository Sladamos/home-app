package com.sladamos.flat.application.backup;

public interface FlatBackupFormat {

    byte[] write(FlatBackup backup);

    FlatBackup read(byte[] file);
}
