package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;

class GameKeysTest {

    @Test
    void keepsEachKeyWithoutSurroundingSpaces() {
        GameKeys keys = new GameKeys(Map.of())
                .with(GameKey.RIOT, "  RGAPI-1234abcd-12ab-34cd-56ef-1234567890ab ")
                .with(GameKey.STEAM, "ABCDEF0123456789ABCDEF0123456789");

        assertThat(keys.of(GameKey.RIOT)).contains("RGAPI-1234abcd-12ab-34cd-56ef-1234567890ab");
        assertThat(keys.of(GameKey.STEAM)).contains("ABCDEF0123456789ABCDEF0123456789");
        assertThat(keys.of(GameKey.LEETIFY)).isEmpty();
        assertThat(keys.known()).containsExactlyInAnyOrder(GameKey.RIOT, GameKey.STEAM);
    }

    @Test
    void replacesAndForgetsAKey() {
        GameKeys keys = new GameKeys(Map.of(GameKey.LEETIFY, "first-key-123"));

        assertThat(keys.with(GameKey.LEETIFY, "second-key-456").of(GameKey.LEETIFY))
                .contains("second-key-456");
        assertThat(keys.without(GameKey.LEETIFY).known()).isEmpty();
        assertThat(keys.without(GameKey.RIOT).of(GameKey.LEETIFY)).contains("first-key-123");
    }

    @Test
    void refusesEmptyOrOddKeys() {
        GameKeys keys = new GameKeys(null);

        assertThat(keys.known()).isEmpty();
        assertThatThrownBy(() -> keys.with(GameKey.RIOT, "   ")).hasMessage("sport.validation.gameKey");
        assertThatThrownBy(() -> keys.with(GameKey.RIOT, null)).hasMessage("sport.validation.gameKey");
        assertThatThrownBy(() -> keys.with(GameKey.RIOT, "short")).hasMessage("sport.validation.gameKey");
        assertThatThrownBy(() -> keys.with(GameKey.RIOT, "two words here")).hasMessage("sport.validation.gameKey");
        assertThatThrownBy(() -> keys.with(GameKey.RIOT, "a".repeat(201))).hasMessage("sport.validation.gameKey");
        assertThatThrownBy(() -> keys.with(GameKey.RIOT, "key=with&query")).hasMessage("sport.validation.gameKey");
    }
}
