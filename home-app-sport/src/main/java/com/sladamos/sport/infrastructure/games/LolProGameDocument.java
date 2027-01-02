package com.sladamos.sport.infrastructure.games;

import java.time.Instant;
import java.util.List;

public record LolProGameDocument(
        String id, String patch, String server, Instant playedAt, List<LolProPlayerDocument> players) {}
