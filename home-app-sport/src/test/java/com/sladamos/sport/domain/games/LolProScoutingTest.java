package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolProProgress;
import com.sladamos.sport.domain.games.lol.LolProScouting;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolProStep;
import com.sladamos.sport.domain.games.lol.LolProStepKind;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class LolProScoutingTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final LolLadder EUW = new LolLadder(LolProServer.EUW, List.of("euw-1", "euw-2"), NOW);
    private static final LolLadder KR = new LolLadder(LolProServer.KR, List.of("kr-1"), NOW);

    @Test
    void readsTheLaddersFirst() {
        assertThat(new LolProScouting(new LolProProgress(List.of(), List.of(), 0), NOW).next())
                .isEqualTo(new LolProStep(LolProStepKind.READ_LADDER, LolProServer.EUW, ""));
        assertThat(new LolProScouting(new LolProProgress(List.of(EUW), List.of(), 0), NOW).next())
                .isEqualTo(new LolProStep(LolProStepKind.READ_LADDER, LolProServer.KR, ""));
    }

    @Test
    void readsALadderAgainAfterAWeek() {
        LolLadder old = new LolLadder(LolProServer.KR, List.of("kr-1"), NOW.minus(Duration.ofDays(8)));

        assertThat(new LolProScouting(new LolProProgress(List.of(EUW, old), List.of(), 0), NOW)
                        .next()
                        .kind())
                .isEqualTo(LolProStepKind.READ_LADDER);
    }

    @Test
    void readsTheWaitingGamesBeforeAskingForMore() {
        LolProProgress progress = new LolProProgress(
                List.of(EUW, KR),
                List.of(new LolPendingGame(LolProServer.KR, "KR_1"), new LolPendingGame(LolProServer.EUW, "EUW1_2")),
                0);

        assertThat(new LolProScouting(progress, NOW).next())
                .isEqualTo(new LolProStep(LolProStepKind.READ_GAME, LolProServer.KR, "KR_1"));
    }

    @Test
    void takesTurnsBetweenServersAndGoesRoundTheLadder() {
        List<LolProStep> steps = java.util.stream.IntStream.range(0, 5)
                .mapToObj(read -> new LolProScouting(new LolProProgress(List.of(EUW, KR), List.of(), read), NOW).next())
                .toList();

        assertThat(steps).extracting(LolProStep::target).containsExactly("euw-1", "kr-1", "euw-2", "kr-1", "euw-1");
        assertThat(steps).extracting(LolProStep::kind).containsOnly(LolProStepKind.READ_PLAYER);
    }
}
