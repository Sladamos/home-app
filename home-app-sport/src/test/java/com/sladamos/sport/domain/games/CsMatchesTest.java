package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsMatch;
import com.sladamos.sport.domain.games.cs.CsMatchPlayer;
import com.sladamos.sport.domain.games.cs.CsMatches;
import com.sladamos.sport.domain.games.cs.CsMate;
import com.sladamos.sport.domain.games.cs.CsMultikills;
import com.sladamos.sport.domain.games.cs.CsSource;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CsMatchesTest {

    private static final SteamId ME = new SteamId("76561197960287930");
    private static final SteamId OLA = new SteamId("76561197960287931");
    private static final SteamId KUBA = new SteamId("76561197960287932");
    private static final SteamId STRANGER = new SteamId("76561197960287933");
    private static final Instant START = Instant.parse("2027-01-01T10:00:00Z");

    @Test
    void changesTheRankAgainstThePreviousMatchOfTheSameKind() {
        CsMatches matches = new CsMatches(
                List.of(
                        match("p1", 0, CsSource.PREMIER, Optional.of(14000), List.of(me(2, 20, 10))),
                        match("f1", 1, CsSource.FACEIT, Optional.of(1300), List.of(me(2, 20, 10))),
                        match("p2", 2, CsSource.PREMIER, Optional.of(14210), List.of(me(2, 20, 10))),
                        match("f2", 3, CsSource.FACEIT, Optional.of(1279), List.of(me(2, 20, 10))),
                        match("c1", 4, CsSource.COMPETITIVE, Optional.empty(), List.of(me(2, 20, 10)))),
                ME);

        assertThat(matches.rankChanges())
                .containsEntry("p2", 210)
                .containsEntry("f2", -21)
                .doesNotContainKeys("p1", "f1", "c1");
        assertThat(matches.best(CsSource.PREMIER)).contains(14210);
        assertThat(matches.best(CsSource.WINGMAN)).isEmpty();
    }

    @Test
    void findsPeoplePlayedWithInAtLeastTwoMatchesOnTheSameSide() {
        CsMatches matches = new CsMatches(
                List.of(
                        match(
                                "1",
                                0,
                                CsSource.PREMIER,
                                Optional.empty(),
                                List.of(me(2, 20, 10), player(OLA, 2), player(KUBA, 3), player(STRANGER, 2))),
                        match(
                                "2",
                                1,
                                CsSource.PREMIER,
                                Optional.empty(),
                                List.of(me(3, 10, 20), player(OLA, 3), player(KUBA, 2))),
                        match(
                                "3",
                                2,
                                CsSource.FACEIT,
                                Optional.empty(),
                                List.of(me(2, 30, 10), player(OLA, 2), player(KUBA, 2)))),
                ME);

        List<CsMate> mates = matches.mates();

        assertThat(mates).hasSize(1);
        CsMate ola = mates.getFirst();
        assertThat(ola.player().steamId()).isEqualTo(OLA);
        assertThat(ola.matches()).isEqualTo(3);
        assertThat(ola.wins()).isEqualTo(2);
        assertThat(ola.kills()).isEqualTo(60);
        assertThat(ola.deaths()).isEqualTo(40);
        assertThat(ola.lastAt()).isEqualTo(START.plusSeconds(7200));
    }

    @Test
    void addsUpTheOwnMultikills() {
        CsMatches matches = new CsMatches(
                List.of(
                        match("1", 0, CsSource.PREMIER, Optional.empty(), List.of(me(2, 20, 10))),
                        match("2", 1, CsSource.PREMIER, Optional.empty(), List.of(me(2, 20, 10), player(OLA, 2))),
                        match("3", 2, CsSource.PREMIER, Optional.empty(), List.of(player(OLA, 2)))),
                ME);

        assertThat(matches.multikills()).isEqualTo(new CsMultikills(2, 2, 0));
        assertThat(matches.own()).extracting(CsMatch::id).containsExactly("1", "2");
    }

    private CsMatch match(String id, int hours, CsSource source, Optional<Integer> rank, List<CsMatchPlayer> players) {
        return new CsMatch(id, START.plusSeconds(hours * 3600L), source, "Mirage", rank, Map.of(2, 13, 3, 9), players);
    }

    private CsMatchPlayer me(int team, int kills, int deaths) {
        return new CsMatchPlayer(
                ME, "Sladamos", team, kills, deaths, 3, 80, 8, new CsMultikills(1, 1, 0), 2, CsHabitReadings.NONE);
    }

    private CsMatchPlayer player(SteamId steamId, int team) {
        return new CsMatchPlayer(
                steamId, "x", team, 10, 10, 3, 70, 4, new CsMultikills(5, 5, 5), 1, CsHabitReadings.NONE);
    }
}
