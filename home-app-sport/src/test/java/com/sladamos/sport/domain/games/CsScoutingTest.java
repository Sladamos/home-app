package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.CsScouting;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CsScoutingTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");

    @Test
    void startsWithThePlayersOfOwnMatches() {
        CsScouting scouting = new CsScouting(List.of(id(1), id(2)), List.of(), NOW);

        assertThat(scouting.next()).contains(id(1));
    }

    @Test
    void followsTheTeammatesOfTheHighestLevelPlayersFirst() {
        CsScouting scouting = new CsScouting(
                List.of(id(1), id(2), id(9)),
                List.of(scouted(1, 5, List.of(id(3))), scouted(2, 8, List.of(id(4), id(1)))),
                NOW);

        assertThat(scouting.next()).contains(id(4));
    }

    @Test
    void goesBackToOwnMatchesWhenNoTeammateIsLeft() {
        CsScouting scouting = new CsScouting(List.of(id(1), id(9)), List.of(scouted(1, 5, List.of(id(1)))), NOW);

        assertThat(scouting.next()).contains(id(9));
    }

    @Test
    void readsAgainAProWhoseReadingIsOlderThanAMonth() {
        CsScoutedPlayer old = new CsScoutedPlayer(
                id(1), Optional.of(10), CsHabitReadings.NONE, List.of(), NOW.minus(Duration.ofDays(40)));

        CsScouting scouting = new CsScouting(List.of(id(1), id(2)), List.of(old), NOW);

        assertThat(scouting.next()).contains(id(1));
    }

    @Test
    void stopsWhenEnoughFreshProsAreKnown() {
        List<CsScoutedPlayer> pros = IntStream.range(0, 100)
                .mapToObj(index -> scouted(100 + index, 10, List.of(id(5000 + index))))
                .toList();

        assertThat(new CsScouting(List.of(id(1)), pros, NOW).next()).isEmpty();
    }

    @Test
    void stopsAfterReadingTheLimitOfPlayers() {
        List<CsScoutedPlayer> many = new ArrayList<>();
        IntStream.range(0, 3000).forEach(index -> many.add(scouted(index, 3, List.of(id(9000 + index)))));

        assertThat(new CsScouting(List.of(id(99999)), many, NOW).next()).isEmpty();
    }

    @Test
    void doesNothingWithoutAnyone() {
        assertThat(new CsScouting(List.of(), List.of(), NOW).next()).isEmpty();
    }

    private CsScoutedPlayer scouted(int number, int level, List<SteamId> teammates) {
        return new CsScoutedPlayer(id(number), Optional.of(level), CsHabitReadings.NONE, teammates, NOW);
    }

    private SteamId id(int number) {
        return new SteamId(String.format("765611979%08d", number));
    }
}
