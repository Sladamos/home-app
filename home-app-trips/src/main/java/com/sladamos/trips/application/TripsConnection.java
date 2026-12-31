package com.sladamos.trips.application;

public interface TripsConnection {

    /** Throws {@code TripsUnavailableException} when the visited trips do not answer. */
    TripsSeat seat();
}
