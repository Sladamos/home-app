package com.sladamos.sport.domain.trail;

import java.time.LocalDate;
import java.util.Optional;

public record ImportedTrack(
        TrackLine line, Optional<String> name, Optional<LocalDate> day, Optional<Integer> durationSeconds) {}
