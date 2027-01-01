package com.sladamos.sport.domain.games.cs;

import java.time.Instant;

public record CsMate(CsMatchPlayer player, int matches, int wins, int kills, int deaths, Instant lastAt) {

    public CsMate together(CsMatch match, CsMatchPlayer own) {
        boolean won = match.outcomeOf(own.team()) == CsOutcome.WIN;
        return new CsMate(
                match.playerOf(player.steamId()).orElse(player),
                matches + 1,
                wins + (won ? 1 : 0),
                kills + own.kills(),
                deaths + own.deaths(),
                match.finishedAt());
    }
}
