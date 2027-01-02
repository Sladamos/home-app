package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.games.lol.LolServer;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolAccountRequest",
        requiredProperties = {"riotId", "server"})
public record LolAccountRequest(String riotId, LolServer server) {}
