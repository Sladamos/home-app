package com.sladamos.trips.application.backup;

public interface TripsBackupStore {

    void keep(TripsBackupFile backup);
}
