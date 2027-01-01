package com.sladamos.sport.infrastructure.games;

import java.time.Instant;

public record CsSnapshotDocument(Instant at, int kills, int deaths) {}
