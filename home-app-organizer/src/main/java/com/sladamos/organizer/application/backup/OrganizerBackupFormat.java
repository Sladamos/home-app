package com.sladamos.organizer.application.backup;

public interface OrganizerBackupFormat {

    byte[] write(OrganizerBackup backup);

    OrganizerBackup read(byte[] file);
}
