package com.sladamos.sport.application.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProProgress;
import com.sladamos.sport.domain.games.lol.LolProServer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SportLolBuildServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final String KEY = "RGAPI-abc-12345";

    private final FakeGames fakeGames = new FakeGames();
    private final SportLolBuildService sportLolBuildService = new SportLolBuildService(
            fakeGames,
            fakeGames,
            fakeGames,
            fakeGames,
            fakeGames,
            new LolBuildViewMapper(fakeGames),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void connect() {
        fakeGames.keys = new GameKeys(Map.of(GameKey.RIOT, KEY));
    }

    @Test
    void waitsForTheRiotKey() {
        fakeGames.keys = new GameKeys(Map.of());

        sportLolBuildService.collectNext();

        assertThat(fakeGames.askedKeys).isEmpty();
        assertThat(fakeGames.proProgress).isEqualTo(new LolProProgress(List.of(), List.of(), 0));
    }

    @Test
    void readsBothLaddersThenTheGamesOfTheirPlayers() {
        fakeGames.ladders.put(LolProServer.EUW, new LolLadder(LolProServer.EUW, List.of("euw-1"), NOW));
        fakeGames.ladders.put(LolProServer.KR, new LolLadder(LolProServer.KR, List.of("kr-1"), NOW));
        fakeGames.soloGames.put("euw-1", List.of("EUW1_1", "EUW1_2"));
        fakeGames.proGames.add(new LolProGame("EUW1_2", "16.24", LolProServer.EUW, NOW, List.of()));

        sportLolBuildService.collectNext();
        sportLolBuildService.collectNext();
        sportLolBuildService.collectNext();

        assertThat(fakeGames.proProgress.ladders())
                .extracting(LolLadder::server)
                .containsExactly(LolProServer.EUW, LolProServer.KR);
        assertThat(fakeGames.proProgress.pending()).containsExactly(new LolPendingGame(LolProServer.EUW, "EUW1_1"));
        assertThat(fakeGames.proProgress.playersRead()).isEqualTo(1);
        assertThat(fakeGames.askedKeys).containsOnly(KEY);
    }

    @Test
    void keepsAGameReadAndCrossesItOff() {
        LolProGame game = new LolProGame("KR_1", "16.24", LolProServer.KR, NOW, List.of());
        fakeGames.remoteProGames.put("KR_1", game);
        fakeGames.proProgress = new LolProProgress(
                List.of(
                        new LolLadder(LolProServer.EUW, List.of("euw-1"), NOW),
                        new LolLadder(LolProServer.KR, List.of("kr-1"), NOW)),
                List.of(new LolPendingGame(LolProServer.KR, "KR_1"), new LolPendingGame(LolProServer.KR, "KR_404")),
                4);

        sportLolBuildService.collectNext();
        sportLolBuildService.collectNext();

        assertThat(fakeGames.proGames).containsExactly(game);
        assertThat(fakeGames.proProgress.pending()).isEmpty();
        assertThat(fakeGames.proProgress.playersRead()).isEqualTo(4);
    }
}
