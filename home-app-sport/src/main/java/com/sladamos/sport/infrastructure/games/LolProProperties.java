package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.games.lol.LolProServer;
import java.net.URI;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.sport.games.pro")
public record LolProProperties(Map<LolProServer, URI> serverAddresses, Map<LolProServer, URI> regionAddresses) {

    public LolProProperties {
        serverAddresses = serverAddresses == null ? Map.of() : Map.copyOf(serverAddresses);
        regionAddresses = regionAddresses == null ? Map.of() : Map.copyOf(regionAddresses);
    }
}
