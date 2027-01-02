package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.cs.CsSnapshot;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolTier;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class LocalGameFilesTest {

    private static final Instant AT = Instant.parse("2027-01-02T10:00:00Z");

    @TempDir
    private Path directory;

    private GameWebProperties properties;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @BeforeEach
    void start() throws IOException {
        properties = new FakeGameServer().properties(directory.resolve("games"));
    }

    @Test
    void addsCsSnapshotsInOrder() {
        LocalCsHistoryRepository repository = new LocalCsHistoryRepository(properties, jsonMapper);
        assertThat(repository.csSnapshots()).isEmpty();

        repository.add(new CsSnapshot(AT, 100, 90));
        repository.add(new CsSnapshot(AT.plusSeconds(60), 120, 100));

        assertThat(new LocalCsHistoryRepository(properties, jsonMapper).csSnapshots())
                .containsExactly(new CsSnapshot(AT, 100, 90), new CsSnapshot(AT.plusSeconds(60), 120, 100));
    }

    @Test
    void addsRankSnapshotsInOrder() {
        LocalLolRankHistoryRepository repository = new LocalLolRankHistoryRepository(properties, jsonMapper);
        LolRankSnapshot first =
                new LolRankSnapshot("puuid", AT, new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 83, 41, 37));
        LolRankSnapshot second = new LolRankSnapshot(
                "puuid", AT.plusSeconds(60), new LolRank(LolQueue.FLEX, LolTier.MASTER, "", 12, 9, 1));

        repository.add(List.of(first));
        repository.add(List.of(second));
        repository.add(List.of());

        assertThat(new LocalLolRankHistoryRepository(properties, jsonMapper).rankSnapshots())
                .containsExactly(first, second);
    }

    @Test
    void startsAgainWhenAHistoryFileIsDamaged() throws IOException {
        Files.createDirectories(directory.resolve("games"));
        Files.writeString(directory.resolve("games/cs-history.json"), "{not json");

        assertThat(new LocalCsHistoryRepository(properties, jsonMapper).csSnapshots())
                .isEmpty();
    }
}
