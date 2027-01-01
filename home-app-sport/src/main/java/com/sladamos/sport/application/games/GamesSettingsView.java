package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.GameKey;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportGamesSettingsView",
        requiredProperties = {"keys", "steamId", "lolAccounts"})
public record GamesSettingsView(
        List<GameKey> keys,
        String steamId,
        List<LolAccountView> lolAccounts) {

    public GamesSettingsView {
        keys = keys == null ? List.of() : List.copyOf(keys);
        lolAccounts = lolAccounts == null ? List.of() : List.copyOf(lolAccounts);
    }
}
