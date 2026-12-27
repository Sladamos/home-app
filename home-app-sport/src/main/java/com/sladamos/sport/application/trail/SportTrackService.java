package com.sladamos.sport.application.trail;

import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.trail.Track;
import com.sladamos.sport.domain.trail.TrackHeights;
import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackRepository;
import com.sladamos.sport.domain.trail.TrackStorage;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SportTrackService {

    private static final String MISSING = "sport.track.notFound";

    private final TrackRepository trackRepository;
    private final TrackStorage trackStorage;
    private final TrackHeights trackHeights;
    private final TrailViewMapper trailViewMapper;
    private final Clock clock;

    public SportTrackService(
            TrackRepository trackRepository,
            TrackStorage trackStorage,
            TrackHeights trackHeights,
            TrailViewMapper trailViewMapper,
            @Qualifier("sportClock") Clock clock) {
        this.trackRepository = trackRepository;
        this.trackStorage = trackStorage;
        this.trackHeights = trackHeights;
        this.trailViewMapper = trailViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public TrackView track(TrackId id) {
        Track track = trackRepository.get(id);
        return trailViewMapper.trackViewOf(track);
    }

    @Transactional(readOnly = true)
    public List<TrackPointView> points(TrackId id) {
        trackRepository.get(id);
        TrackLine line = trackStorage.line(id).orElseThrow(() -> new SportNotFoundException(MISSING));
        return trailViewMapper.pointViewsOf(line);
    }

    @Transactional(readOnly = true)
    public byte[] file(TrackId id) {
        trackRepository.get(id);
        return trackStorage.file(id).orElseThrow(() -> new SportNotFoundException(MISSING));
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public PutOutcome put(PutTrackCommand command) {
        Optional<Track> existing = trackRepository.findById(command.id());
        if (existing.isPresent()) {
            return PutOutcome.ALREADY_EXISTED;
        }
        TrackLine simplified = command.line().simplified();
        TrackLine line = withHeights(simplified);
        trackStorage.store(command.id(), line);
        Track track = new Track(command.id(), line.measures(), LocalDate.now(clock));
        trackRepository.save(track);
        return PutOutcome.CREATED;
    }

    private TrackLine withHeights(TrackLine line) {
        if (!line.lacksHeights()) {
            return line;
        }
        try {
            return trackHeights.filled(line);
        } catch (SportServiceUnavailableException exception) {
            return line;
        }
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void removeUnused() {
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);
        List<Track> unused = trackRepository.unusedStoredBefore(yesterday);
        unused.forEach(this::remove);
    }

    private void remove(Track track) {
        trackRepository.remove(track.id());
        trackStorage.remove(track.id());
    }
}
