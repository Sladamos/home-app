package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolRunePage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class LocalLolProGameRepositoryTest {

    @TempDir
    private Path directory;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void keepsGamesBetweenStarts() throws IOException {
        LocalLolProGameRepository repository = repositoryOver();
        LolProGame game = game("EUW1_1", "16.24");

        repository.add(game);
        repository.add(game);

        LocalLolProGameRepository again = repositoryOver();
        assertThat(again.games()).containsExactly(game);
        assertThat(again.knows("EUW1_1")).isTrue();
        assertThat(again.knows("EUW1_2")).isFalse();
    }

    @Test
    void keepsOnlyTheTwoNewestPatches() throws IOException {
        LocalLolProGameRepository repository = repositoryOver();
        repository.add(game("EUW1_1", "16.22"));
        repository.add(game("EUW1_2", "16.23"));
        repository.add(game("EUW1_3", "16.24"));
        repository.add(game("EUW1_4", "16.9"));

        assertThat(repository.games()).extracting(LolProGame::id).containsExactly("EUW1_2", "EUW1_3");
        assertThat(repositoryOver().games()).extracting(LolProGame::id).containsExactly("EUW1_2", "EUW1_3");
    }

    @Test
    void skipsDamagedLines() throws IOException {
        repositoryOver().add(game("EUW1_1", "16.24"));
        Files.writeString(
                directory.resolve("games/lol-pro-games.jsonl"),
                "nonsense\n{\"id\":\"x\"}\n",
                java.nio.file.StandardOpenOption.APPEND);

        assertThat(repositoryOver().games()).extracting(LolProGame::id).containsExactly("EUW1_1");
    }

    private LocalLolProGameRepository repositoryOver() throws IOException {
        FakeGameServer server = new FakeGameServer();
        GameWebProperties properties = server.properties(directory.resolve("games"));
        server.stop();
        return new LocalLolProGameRepository(properties, jsonMapper);
    }

    private LolProGame game(String id, String patch) {
        return new LolProGame(
                id,
                patch,
                LolProServer.EUW,
                Instant.parse("2027-01-01T10:00:00Z"),
                List.of(new LolProPlayer(
                        222,
                        "BOTTOM",
                        100,
                        true,
                        List.of(6672, 3031),
                        List.of(1055, 2003),
                        List.of(4, 7),
                        new LolRunePage(8000, List.of(8008), 8100, List.of(8139), List.of(5005)),
                        "1312")));
    }
}
