package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GameKeysTest {

    @Test
    void keepsEachKeyWithoutSurroundingSpaces() {
        GameKeys keys = new GameKeys(Map.of(
                GameKey.RIOT, "  RGAPI-1234abcd-12ab-34cd-56ef-1234567890ab ",
                GameKey.STEAM, "ABCDEF0123456789ABCDEF0123456789"));

        assertThat(keys.of(GameKey.RIOT)).contains("RGAPI-1234abcd-12ab-34cd-56ef-1234567890ab");
        assertThat(keys.of(GameKey.STEAM)).contains("ABCDEF0123456789ABCDEF0123456789");
        assertThat(keys.of(GameKey.LEETIFY)).isEmpty();
        assertThat(keys.known()).containsExactlyInAnyOrder(GameKey.RIOT, GameKey.STEAM);
    }

    @Test
    void leavesOutEmptyOrOddKeys() {
        Map<GameKey, String> written = new HashMap<>();
        written.put(GameKey.STEAM, "   ");
        written.put(GameKey.RIOT, "two words here");
        written.put(GameKey.LEETIFY, null);

        assertThat(new GameKeys(written).known()).isEmpty();
        assertThat(new GameKeys(null).known()).isEmpty();
        assertThat(new GameKeys(Map.of(GameKey.RIOT, "short")).known()).isEmpty();
        assertThat(new GameKeys(Map.of(GameKey.RIOT, "a".repeat(201))).known()).isEmpty();
        assertThat(new GameKeys(Map.of(GameKey.RIOT, "key=with&query")).known()).isEmpty();
    }
}
