package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.Trip;
import com.sladamos.sport.domain.trail.TripId;
import com.sladamos.sport.domain.trail.TripRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportTripTrashService {

    private final TripRepository tripRepository;
    private final TrailReferences trailReferences;
    private final TrailViewMapper trailViewMapper;
    private final Clock clock;

    public SportTripTrashService(
            TripRepository tripRepository,
            TrailReferences trailReferences,
            TrailViewMapper trailViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.tripRepository = tripRepository;
        this.trailReferences = trailReferences;
        this.trailViewMapper = trailViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedTripView> all() {
        return tripRepository.trashed().stream().map(this::viewOf).toList();
    }

    public void moveToTrash(TripId id) {
        Trip trip = tripRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Trip trashed = trip.trashed(today);
        tripRepository.save(trashed);
    }

    public void restore(TripId id) {
        Trip trip = tripRepository.get(id);
        Trip restored = trip.restored();
        tripRepository.save(restored);
    }

    public void empty() {
        List<Trip> trashed = tripRepository.trashed();
        trashed.stream().map(Trip::id).forEach(tripRepository::remove);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Trip> trashed = tripRepository.trashed();
        trashed.stream()
                .filter(trip -> trip.trash().isDueForPurge(today))
                .map(Trip::id)
                .forEach(tripRepository::remove);
    }

    private TrashedTripView viewOf(Trip trip) {
        Track track = trailReferences.trackOf(trip.details().track().trackId());
        return trailViewMapper.trashedTripViewOf(trip, track);
    }
}
