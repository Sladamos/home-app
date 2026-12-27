package com.sladamos.sport.domain.trail;

import java.util.Optional;

public record RouteChanges(
        Optional<String> name,
        Optional<String> note,
        Optional<String> region,
        Optional<TrailDuration> estimate,
        Optional<TrackId> trackId) {

    public RouteDetails appliedTo(RouteDetails details) {
        TrailNaming naming = new TrailNaming(
                name.orElse(details.naming().name()),
                note.orElse(details.naming().note()));
        return new RouteDetails(
                details.kind(),
                naming,
                region.orElse(details.region()),
                estimate.orElse(details.estimate()),
                trackId.orElse(details.trackId()));
    }
}
