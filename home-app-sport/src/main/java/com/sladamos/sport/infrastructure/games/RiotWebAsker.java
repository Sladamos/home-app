package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import java.net.URI;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class RiotWebAsker {

    private static final String UNAVAILABLE = "sport.games.riotUnavailable";
    private static final String WRONG_KEY = "sport.games.riotKey";
    private static final String BUSY = "sport.games.riotBusy";
    private static final String KEY_HEADER = "X-Riot-Token";

    private final GameWebClient gameWebClient;
    private final RiotPause riotPause;

    public RiotWebAsker(GameWebClient gameWebClient, RiotPause riotPause) {
        this.gameWebClient = gameWebClient;
        this.riotPause = riotPause;
    }

    public Optional<JsonNode> json(URI address, String key) {
        if (riotPause.waiting()) {
            throw new SportServiceUnavailableException(BUSY, null);
        }
        GameWebAnswer answer = gameWebClient.ask(new GameWebQuestion(address, Map.of(KEY_HEADER, key), UNAVAILABLE));
        if (answer.refusedTheKey()) {
            throw new SportServiceUnavailableException(WRONG_KEY, null);
        }
        if (answer.tooMany()) {
            riotPause.waitFor(answer.waitFor());
            throw new SportServiceUnavailableException(BUSY, null);
        }
        if (answer.missing()) {
            return Optional.empty();
        }
        if (!answer.succeeded()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return Optional.of(gameWebClient.jsonOf(answer, UNAVAILABLE));
    }
}
