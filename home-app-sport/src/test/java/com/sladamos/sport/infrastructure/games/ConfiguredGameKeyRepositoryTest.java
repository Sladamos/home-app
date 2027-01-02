package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import org.junit.jupiter.api.Test;

class ConfiguredGameKeyRepositoryTest {

    @Test
    void readsTheKeysWrittenInTheConfiguration() {
        GameKeyProperties properties = new GameKeyProperties("STEAM0123456789", null, " RGAPI-abc-12345 ");

        GameKeys keys = new ConfiguredGameKeyRepository(properties).keys();

        assertThat(keys.of(GameKey.STEAM)).contains("STEAM0123456789");
        assertThat(keys.of(GameKey.RIOT)).contains("RGAPI-abc-12345");
        assertThat(keys.of(GameKey.LEETIFY)).isEmpty();
    }

    @Test
    void knowsNoKeysWhenTheConfigurationHasNone() {
        GameKeys keys = new ConfiguredGameKeyRepository(new GameKeyProperties(null, null, null)).keys();

        assertThat(keys.known()).isEmpty();
    }
}
