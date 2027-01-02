package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.lol.LolPickedChampion;
import com.sladamos.sport.domain.games.lol.LolPositionGuess;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProServer;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class LolPositionGuessTest {

    private static final int SMITE = 11;
    private static final int FLASH = 4;
    private static final int HEAL = 7;
    private static final int TELEPORT = 12;
    private static final int IGNITE = 14;

    private final LolProGame usual = new LolProGame(
            "EUW1_1",
            "16.24",
            LolProServer.EUW,
            Instant.parse("2027-01-01T10:00:00Z"),
            List.of(
                    player(164, "TOP"),
                    player(64, "JUNGLE"),
                    player(103, "MIDDLE"),
                    player(222, "BOTTOM"),
                    player(412, "UTILITY"),
                    player(103, "MIDDLE")));

    @Test
    void givesEveryChampionItsUsualPosition() {
        List<String> positions = new LolPositionGuess(List.of(usual))
                .positionsOf(List.of(
                        new LolPickedChampion(412, List.of(FLASH, IGNITE)),
                        new LolPickedChampion(222, List.of(FLASH, HEAL)),
                        new LolPickedChampion(103, List.of(FLASH, IGNITE)),
                        new LolPickedChampion(64, List.of(FLASH, SMITE)),
                        new LolPickedChampion(164, List.of(FLASH, TELEPORT))));

        assertThat(positions).containsExactly("UTILITY", "BOTTOM", "MIDDLE", "JUNGLE", "TOP");
    }

    @Test
    void sendsTheChampionWithSmiteToTheJungleEvenOffItsUsualPosition() {
        List<String> positions = new LolPositionGuess(List.of(usual))
                .positionsOf(List.of(
                        new LolPickedChampion(103, List.of(FLASH, SMITE)),
                        new LolPickedChampion(64, List.of(FLASH, IGNITE)),
                        new LolPickedChampion(164, List.of(FLASH, TELEPORT)),
                        new LolPickedChampion(222, List.of(FLASH, HEAL)),
                        new LolPickedChampion(412, List.of(FLASH, IGNITE))));

        assertThat(positions.getFirst()).isEqualTo("JUNGLE");
        assertThat(positions.get(1)).isEqualTo("MIDDLE");
    }

    @Test
    void leavesPositionsEmptyForATeamThatIsNotFive() {
        assertThat(new LolPositionGuess(List.of(usual)).positionsOf(List.of(new LolPickedChampion(103, List.of()))))
                .containsExactly("");
    }

    private LolProPlayer player(int championId, String position) {
        return new LolProPlayer(championId, position, 100, true, List.of(), List.of(), List.of(), null, "");
    }
}
