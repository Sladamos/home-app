package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(
        name = "SportLolLiveView",
        requiredProperties = {"queue", "startedAt", "champion", "championPicture"})
public record LolLiveView(
        LolQueue queue,
        Instant startedAt,
        String champion,
        String championPicture) {}
