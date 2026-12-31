package com.sladamos.trips.application.trip;

import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.exception.TripsConflictException;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.trip.Trip;
import com.sladamos.trips.domain.trip.TripDetails;
import com.sladamos.trips.domain.trip.TripId;
import com.sladamos.trips.domain.trip.TripRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class TripService {

    private final TripRepository tripRepository;
    private final TripsChanges tripsChanges;

    public TripService(TripRepository tripRepository, TripsChanges tripsChanges) {
        this.tripRepository = tripRepository;
        this.tripsChanges = tripsChanges;
    }

    public PutOutcome put(PutTripCommand command) {
        Optional<Trip> existing = tripRepository.find(command.id());
        if (existing.isPresent()) {
            return PutOutcome.UNCHANGED;
        }
        Trip trip = new Trip(command.id(), command.details(), Version.FIRST);
        Change<Trip> change = tripsChanges.of(trip);
        tripRepository.insert(change);
        return PutOutcome.CREATED;
    }

    public void change(ChangeTripCommand command) {
        Trip trip = tripRepository.find(command.id()).orElseThrow(() -> new TripsNotFoundException("trips.notFound"));
        TripChanges changes = command.changes();
        trip.version().mustMatch(changes.version());
        TripDetails before = trip.details();
        TripDetails details = new TripDetails(
                changes.place().map(TripText::new).orElse(before.place()),
                changes.dates().orElse(before.dates()),
                changes.note().map(TripText::new).orElse(before.note()));
        Trip changed = new Trip(trip.id(), details, trip.version().next());
        Change<Trip> change = tripsChanges.of(changed);
        if (!tripRepository.update(change)) {
            throw new TripsConflictException("trips.conflict");
        }
    }

    public Trip existing(TripId id) {
        return tripRepository.find(id).orElseThrow(() -> new TripsNotFoundException("trips.notFound"));
    }
}
