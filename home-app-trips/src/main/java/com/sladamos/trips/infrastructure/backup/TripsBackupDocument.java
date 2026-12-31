package com.sladamos.trips.infrastructure.backup;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record TripsBackupDocument(String module, Instant createdAt, Map<String, List<Map<String, String>>> tables) {}
