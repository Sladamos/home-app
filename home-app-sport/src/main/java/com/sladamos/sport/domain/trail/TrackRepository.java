package com.sladamos.sport.domain.trail;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TrackRepository {

    List<Track> all();

    Optional<Track> findById(TrackId id);

    Track get(TrackId id);

    void save(Track track);

    void remove(TrackId id);

    List<Track> unusedStoredBefore(LocalDate day);
}
