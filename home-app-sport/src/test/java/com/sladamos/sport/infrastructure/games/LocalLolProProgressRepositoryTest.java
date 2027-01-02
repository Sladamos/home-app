package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolProProgress;
import com.sladamos.sport.domain.games.lol.LolProServer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class LocalLolProProgressRepositoryTest {

    @TempDir
    private Path directory;

    @Test
    void startsWithNothing() throws IOException {
        assertThat(repositoryOver().progress()).isEqualTo(new LolProProgress(List.of(), List.of(), 0));
    }

    @Test
    void keepsTheProgressBetweenStarts() throws IOException {
        LolProProgress progress = new LolProProgress(
                List.of(new LolLadder(LolProServer.KR, List.of("kr-1", "kr-2"), Instant.parse("2027-01-01T10:00:00Z"))),
                List.of(new LolPendingGame(LolProServer.KR, "KR_1")),
                7);

        repositoryOver().save(progress);

        assertThat(repositoryOver().progress()).isEqualTo(progress);
    }

    @Test
    void readsADamagedFileAsNothingWaiting() throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve("lol-pro-progress.json"), "{broken");

        assertThat(repositoryOver().progress()).isEqualTo(new LolProProgress(List.of(), List.of(), 0));
    }

    private LocalLolProProgressRepository repositoryOver() throws IOException {
        FakeGameServer server = new FakeGameServer();
        GameWebProperties properties = server.properties(directory);
        server.stop();
        return new LocalLolProProgressRepository(
                properties, JsonMapper.builder().build());
    }
}
