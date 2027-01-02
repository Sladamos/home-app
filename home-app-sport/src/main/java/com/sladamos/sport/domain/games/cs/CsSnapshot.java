package com.sladamos.sport.domain.games.cs;

import java.time.Instant;

public record CsSnapshot(Instant at, int kills, int deaths) {

    public double killsPerDeath() {
        return deaths == 0 ? kills : (double) kills / deaths;
    }
}
