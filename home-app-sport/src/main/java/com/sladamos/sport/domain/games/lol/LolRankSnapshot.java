package com.sladamos.sport.domain.games.lol;

import java.time.Instant;

public record LolRankSnapshot(String puuid, Instant at, LolRank rank) {}
