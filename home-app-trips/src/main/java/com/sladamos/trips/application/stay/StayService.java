package com.sladamos.trips.application.stay;

import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.application.trip.TripService;
import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.exception.TripsConflictException;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.stay.Stay;
import com.sladamos.trips.domain.stay.StayAddress;
import com.sladamos.trips.domain.stay.StayDetails;
import com.sladamos.trips.domain.stay.StayRepository;
import com.sladamos.trips.domain.trip.TripId;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class StayService {

    private final StayRepository stayRepository;
    private final TripService tripService;
    private final TripsChanges tripsChanges;

    public StayService(StayRepository stayRepository, TripService tripService, TripsChanges tripsChanges) {
        this.stayRepository = stayRepository;
        this.tripService = tripService;
        this.tripsChanges = tripsChanges;
    }

    public PutOutcome put(PutStayCommand command) {
        Optional<Stay> existing = stayRepository.find(command.id());
        if (existing.isPresent()) {
            return PutOutcome.UNCHANGED;
        }
        tripService.existing(command.tripId());
        Stay stay = new Stay(command.id(), command.tripId(), command.details(), Version.FIRST);
        Change<Stay> change = tripsChanges.of(stay);
        stayRepository.insert(change);
        return PutOutcome.CREATED;
    }

    public TripId change(ChangeStayCommand command) {
        Stay stay = stayRepository.find(command.id()).orElseThrow(() -> new TripsNotFoundException("trips.notFound"));
        StayChanges changes = command.changes();
        stay.version().mustMatch(changes.version());
        StayDetails before = stay.details();
        StayTextChanges texts = changes.texts();
        StayAddress address = new StayAddress(
                texts.address().map(TripText::new).orElse(before.address().street()),
                texts.link().map(TripLink::new).orElse(before.address().link()));
        StayDetails details = new StayDetails(
                changes.name().map(TripText::new).orElse(before.name()),
                changes.dates().orElse(before.dates()),
                changes.checkIn().orElse(before.checkIn()),
                changes.price().orElse(before.price()),
                changes.booked().orElse(before.booked()),
                address,
                texts.note().map(TripText::new).orElse(before.note()));
        Stay changed =
                new Stay(stay.id(), stay.tripId(), details, stay.version().next());
        Change<Stay> change = tripsChanges.of(changed);
        if (!stayRepository.update(change)) {
            throw new TripsConflictException("trips.conflict");
        }
        return stay.tripId();
    }
}
