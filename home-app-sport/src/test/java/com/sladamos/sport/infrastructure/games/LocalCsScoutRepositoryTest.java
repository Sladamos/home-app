package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.cs.CsHabit;
import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class LocalCsScoutRepositoryTest {

    private static final Instant AT = Instant.parse("2027-01-02T10:00:00Z");
    private static final SteamId FIRST = new SteamId("76561197960287931");
    private static final SteamId SECOND = new SteamId("76561197960287932");

    @TempDir
    private Path directory;

    private GameWebProperties properties;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @BeforeEach
    void start() throws IOException {
        properties = new FakeGameServer().properties(directory.resolve("games"));
    }

    @Test
    void remembersSeedsOnceInTheOrderTheyCame() {
        LocalCsScoutRepository repository = new LocalCsScoutRepository(properties, jsonMapper);

        repository.seed(List.of(FIRST, SECOND));
        repository.seed(List.of(SECOND));

        assertThat(new LocalCsScoutRepository(properties, jsonMapper).seeds()).containsExactly(FIRST, SECOND);
    }

    @Test
    void keepsOnlyTheNewestTwoThousandSeeds() {
        LocalCsScoutRepository repository = new LocalCsScoutRepository(properties, jsonMapper);

        repository.seed(IntStream.range(0, 2100)
                .mapToObj(index -> new SteamId(String.format("765611979%08d", index)))
                .toList());

        assertThat(repository.seeds()).hasSize(2000).startsWith(new SteamId("76561197900000100"));
    }

    @Test
    void keepsTheNewestReadingOfAPlayerWithHabitsAndTeammates() {
        LocalCsScoutRepository repository = new LocalCsScoutRepository(properties, jsonMapper);
        CsScoutedPlayer old = new CsScoutedPlayer(FIRST, Optional.of(9), CsHabitReadings.NONE, List.of(), AT);
        CsScoutedPlayer fresh = new CsScoutedPlayer(
                FIRST,
                Optional.of(10),
                new CsHabitReadings(Map.of(CsHabit.REFRAGS, 57.3)),
                List.of(SECOND),
                AT.plusSeconds(60));

        repository.keep(old);
        repository.keep(fresh);
        repository.keep(new CsScoutedPlayer(SECOND, Optional.empty(), CsHabitReadings.NONE, List.of(), AT));

        assertThat(new LocalCsScoutRepository(properties, jsonMapper).scouted())
                .containsExactly(
                        fresh, new CsScoutedPlayer(SECOND, Optional.empty(), CsHabitReadings.NONE, List.of(), AT));
    }

    @Test
    void startsAgainFromNothingWhenTheFileIsDamaged() throws IOException {
        Files.createDirectories(properties.directory());
        Files.writeString(properties.directory().resolve("cs-scouting.json"), "{not json", StandardCharsets.UTF_8);

        LocalCsScoutRepository repository = new LocalCsScoutRepository(properties, jsonMapper);

        assertThat(repository.seeds()).isEmpty();
        assertThat(repository.scouted()).isEmpty();
    }
}
