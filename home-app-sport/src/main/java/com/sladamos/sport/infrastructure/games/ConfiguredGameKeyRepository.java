package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.GameKeys;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Repository;

@Repository
public class ConfiguredGameKeyRepository implements GameKeyRepository {

    private final GameKeys keys;

    public ConfiguredGameKeyRepository(GameKeyProperties gameKeyProperties) {
        Map<GameKey, String> written = new EnumMap<>(GameKey.class);
        written.put(GameKey.STEAM, gameKeyProperties.steam());
        written.put(GameKey.LEETIFY, gameKeyProperties.leetify());
        written.put(GameKey.RIOT, gameKeyProperties.riot());
        this.keys = new GameKeys(written);
    }

    @Override
    public GameKeys keys() {
        return keys;
    }
}
