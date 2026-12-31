package com.sladamos.trips.application;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.Changer;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/** Stamps every change with the person who makes it and the moment. */
@Component
public class TripsChanges {

    private final TripsConnection tripsConnection;
    private final Clock clock;

    public TripsChanges(TripsConnection tripsConnection, @Qualifier("tripsClock") Clock clock) {
        this.tripsConnection = tripsConnection;
        this.clock = clock;
    }

    public <T> Change<T> of(T value) {
        TripsSeat seat = tripsConnection.seat();
        Changer changer = new Changer(seat.me(), clock.instant(), LocalDate.now(clock));
        return new Change<>(value, changer);
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public TripsSeat seat() {
        return tripsConnection.seat();
    }
}
