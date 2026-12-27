package com.sladamos.sport.application.trail;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripDetails;
import com.sladamos.sport.domain.trail.TripId;
import com.sladamos.sport.domain.trail.TripRepository;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportTripService {

    private final TripRepository tripRepository;
    private final TrailReferences trailReferences;
    private final TrailViewMapper trailViewMapper;

    public SportTripService(
            TripRepository tripRepository, TrailReferences trailReferences, TrailViewMapper trailViewMapper) {
        this.tripRepository = tripRepository;
        this.trailReferences = trailReferences;
        this.trailViewMapper = trailViewMapper;
    }

    @Transactional(readOnly = true)
    public List<TripView> all() {
        return tripRepository.active().stream().map(this::viewOf).toList();
    }

    @Transactional(readOnly = true)
    public TripView trip(TripId id) {
        Trip trip = tripRepository.get(id);
        return viewOf(trip);
    }

    public PutOutcome put(PutTripCommand command) {
        trailReferences.requireKnown(command.details());
        Optional<Trip> existing = tripRepository.findById(command.id());
        Trip trip = existing.map(known -> known.changed(command.details()))
                .orElseGet(() -> new Trip(command.id(), command.details(), new TrashMark(Optional.empty())));
        tripRepository.save(trip);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void change(ChangeTripCommand command) {
        Trip trip = tripRepository.get(command.id());
        TripDetails details = command.changes().appliedTo(trip.details());
        trailReferences.requireKnown(details.track().trackId());
        Trip changed = trip.changed(details);
        tripRepository.save(changed);
    }

    private TripView viewOf(Trip trip) {
        Track track = trailReferences.trackOf(trip.details().track().trackId());
        return trailViewMapper.tripViewOf(trip, track);
    }
}
