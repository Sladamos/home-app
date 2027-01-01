package com.sladamos.sport.infrastructure.games;

import java.time.Instant;

public record LolRankSnapshotDocument(
        String puuid, Instant at, String queue, String tier, String division, int points, int wins, int losses) {}
