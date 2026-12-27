package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrailKind;

public record RouteAlongCommand(TrailKind kind, TrackLine waypoints) {}
