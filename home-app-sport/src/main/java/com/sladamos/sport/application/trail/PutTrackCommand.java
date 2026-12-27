package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackLine;

public record PutTrackCommand(TrackId id, TrackLine line) {}
