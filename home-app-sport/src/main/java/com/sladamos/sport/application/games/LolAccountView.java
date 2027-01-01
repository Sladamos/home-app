package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolServer;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolAccountView",
        requiredProperties = {"riotId", "server"})
public record LolAccountView(
        String riotId,
        LolServer server) {}
