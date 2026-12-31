package com.sladamos.trips.application.backup;

public interface TripsContentsRepository {

    TripsContents current();

    void replace(TripsContents contents);
}
