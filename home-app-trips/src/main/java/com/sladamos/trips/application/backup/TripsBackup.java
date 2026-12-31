package com.sladamos.trips.application.backup;

import java.time.Instant;

public record TripsBackup(Instant createdAt, TripsContents contents) {}
