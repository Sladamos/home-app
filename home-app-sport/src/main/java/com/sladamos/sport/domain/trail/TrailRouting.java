package com.sladamos.sport.domain.trail;

public interface TrailRouting {

    TrackLine along(TrailKind kind, TrackLine waypoints);
}
