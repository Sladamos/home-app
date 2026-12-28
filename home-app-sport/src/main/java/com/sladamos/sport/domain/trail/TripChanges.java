package com.sladamos.sport.domain.trail;

import java.time.LocalDate;
import java.util.Optional;

public record TripChanges(
        Optional<String> name,
        Optional<String> note,
        Optional<LocalDate> day,
        Optional<TrailDuration> duration,
        Optional<TrackId> trackId) {

    public TripDetails appliedTo(TripDetails details) {
        TrailNaming naming = new TrailNaming(
                name.orElse(details.naming().name()),
                note.orElse(details.naming().note()));
        TripTrack track = new TripTrack(
                trackId.orElse(details.track().trackId()), details.track().routeId());
        return new TripDetails(
                details.kind(), naming, day.orElse(details.day()), duration.orElse(details.duration()), track);
    }
}
