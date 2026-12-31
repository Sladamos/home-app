package com.sladamos.trips.application.place;

import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.application.trip.TripService;
import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import com.sladamos.trips.domain.exception.TripsConflictException;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.place.Place;
import com.sladamos.trips.domain.place.PlaceDetails;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.PlaceRepository;
import com.sladamos.trips.domain.place.PlaceSpot;
import com.sladamos.trips.domain.place.Wish;
import com.sladamos.trips.domain.place.WishMarks;
import com.sladamos.trips.domain.trip.Trip;
import com.sladamos.trips.domain.trip.TripId;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class PlaceService {

    private final PlaceRepository placeRepository;
    private final TripService tripService;
    private final TripsChanges tripsChanges;

    public PlaceService(PlaceRepository placeRepository, TripService tripService, TripsChanges tripsChanges) {
        this.placeRepository = placeRepository;
        this.tripService = tripService;
        this.tripsChanges = tripsChanges;
    }

    public PutOutcome put(PutPlaceCommand command) {
        Optional<Place> existing = placeRepository.find(command.id());
        if (existing.isPresent()) {
            return PutOutcome.UNCHANGED;
        }
        Trip trip = tripService.existing(command.tripId());
        requireDayOf(trip, command.spot());
        Place place = new Place(command.id(), command.tripId(), command.details(), command.spot(), Version.FIRST);
        Change<Place> change = tripsChanges.of(place);
        placeRepository.insert(change);
        return PutOutcome.CREATED;
    }

    public TripId change(ChangePlaceCommand command) {
        Place place = existing(command.id());
        PlaceChanges changes = command.changes();
        place.version().mustMatch(changes.version());
        PlaceDetails before = place.details();
        PlaceDetails details = new PlaceDetails(
                changes.name().map(TripText::new).orElse(before.name()),
                changes.time().orElse(before.time()),
                changes.note().map(TripText::new).orElse(before.note()),
                changes.link().map(TripLink::new).orElse(before.link()));
        Place changed = new Place(
                place.id(),
                place.tripId(),
                details,
                place.spot(),
                place.version().next());
        save(changed);
        return place.tripId();
    }

    public TripId move(MovePlaceCommand command) {
        Place place = existing(command.id());
        place.version().mustMatch(command.version());
        Trip trip = tripService.existing(place.tripId());
        requireDayOf(trip, command.spot());
        Place moved = place.movedTo(command.spot());
        save(moved);
        return place.tripId();
    }

    public TripId mark(MarkPlaceCommand command) {
        Place place = existing(command.id());
        PersonId me = tripsChanges.seat().me();
        List<Wish> wishes = placeRepository.wishesOf(place.tripId());
        WishMarks before = wishes.stream()
                .filter(wish ->
                        wish.placeId().equals(place.id()) && wish.personId().equals(me))
                .map(Wish::marks)
                .findFirst()
                .orElse(new WishMarks(false, false));
        PlaceMarks marks = command.marks();
        WishMarks after =
                new WishMarks(marks.wants().orElse(before.wants()), marks.been().orElse(before.been()));
        placeRepository.mark(new Wish(place.id(), me, after));
        return place.tripId();
    }

    private void save(Place changed) {
        Change<Place> change = tripsChanges.of(changed);
        if (!placeRepository.update(change)) {
            throw new TripsConflictException("trips.conflict");
        }
    }

    private Place existing(PlaceId id) {
        return placeRepository.find(id).orElseThrow(() -> new TripsNotFoundException("trips.notFound"));
    }

    private void requireDayOf(Trip trip, PlaceSpot spot) {
        Optional<LocalDate> day = spot.day();
        List<LocalDate> days = trip.details().dates().days();
        if (day.isPresent() && !days.contains(day.get())) {
            throw new InvalidTripsValueException("trips.validation.day");
        }
    }
}
