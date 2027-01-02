package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.games.lol.LolServer;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.sport.games")
public record GameWebProperties(
        Duration answerTimeout,
        URI steamAddress,
        URI leetifyAddress,
        URI riotRegionAddress,
        Map<LolServer, URI> riotServerAddresses,
        URI riotPicturesAddress,
        String rankCrestAddress,
        Path directory) {

    public GameWebProperties {
        riotServerAddresses = riotServerAddresses == null ? Map.of() : Map.copyOf(riotServerAddresses);
    }
}
