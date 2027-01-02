package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolServer;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class StoredLolGamesTest {

    @TempDir
    Path directory;

    private StoredLolGames storedLolGames() {
        GameWebProperties properties = new GameWebProperties(
                Duration.ofSeconds(1),
                URI.create("http://127.0.0.1:1"),
                URI.create("http://127.0.0.1:1"),
                URI.create("http://127.0.0.1:1"),
                Map.of(LolServer.EUNE, URI.create("http://127.0.0.1:1")),
                URI.create("http://127.0.0.1:1"),
                "http://127.0.0.1:1/{tier}.svg",
                directory);
        return new StoredLolGames(properties, JsonMapper.builder().build());
    }

    @Test
    void keepsAGameAndReadsItBack() {
        StoredLolGames storedLolGames = storedLolGames();

        storedLolGames.write("EUN1_123", "{\"metadata\":{\"matchId\":\"EUN1_123\"}}");

        assertThat(storedLolGames.read("EUN1_123")).hasValueSatisfying(game -> assertThat(
                        game.path("metadata").path("matchId").asString())
                .isEqualTo("EUN1_123"));
        assertThat(directory.resolve("lol-games").resolve("EUN1_123.json")).exists();
    }

    @Test
    void readsNothingForAGameNeverKept() {
        assertThat(storedLolGames().read("EUN1_404")).isEmpty();
    }

    @Test
    void neverWritesOrReadsOutsideItsFolder() throws Exception {
        StoredLolGames storedLolGames = storedLolGames();
        Files.writeString(directory.resolve("secret.json"), "{\"secret\":true}");

        storedLolGames.write("../EUN1_1", "{}");
        storedLolGames.write("EUN1_1/../../x", "{}");

        assertThat(storedLolGames.read("../secret")).isEmpty();
        assertThat(storedLolGames.read(null)).isEmpty();
        assertThat(directory.resolve("EUN1_1.json")).doesNotExist();
        assertThat(directory.resolve("x.json")).doesNotExist();
    }
}
