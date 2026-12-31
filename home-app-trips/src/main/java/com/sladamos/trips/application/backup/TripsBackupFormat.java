package com.sladamos.trips.application.backup;

public interface TripsBackupFormat {

    byte[] write(TripsBackup backup);

    TripsBackup read(byte[] file);
}
