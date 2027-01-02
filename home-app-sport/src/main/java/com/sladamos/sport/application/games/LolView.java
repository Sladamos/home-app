package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportLolView",
        requiredProperties = {"readAt", "accounts", "games", "masteries", "rankHistory"})
public record LolView(
        Instant readAt,
        List<LolAccountStateView> accounts,
        List<LolGameView> games,
        List<LolMasteryView> masteries,
        List<LolRankPointView> rankHistory) {

    public LolView {
        accounts = accounts == null ? List.of() : List.copyOf(accounts);
        games = games == null ? List.of() : List.copyOf(games);
        masteries = masteries == null ? List.of() : List.copyOf(masteries);
        rankHistory = rankHistory == null ? List.of() : List.copyOf(rankHistory);
    }
}
