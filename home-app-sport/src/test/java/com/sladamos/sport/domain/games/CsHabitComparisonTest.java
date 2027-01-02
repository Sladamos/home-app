package com.sladamos.sport.domain.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.sladamos.sport.domain.games.cs.CsHabit;
import com.sladamos.sport.domain.games.cs.CsHabitComparison;
import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsHabitReport;
import com.sladamos.sport.domain.games.cs.CsHabitStanding;
import com.sladamos.sport.domain.games.cs.CsHabitTrend;
import com.sladamos.sport.domain.games.cs.CsMatch;
import com.sladamos.sport.domain.games.cs.CsMatchPlayer;
import com.sladamos.sport.domain.games.cs.CsMatches;
import com.sladamos.sport.domain.games.cs.CsMultikills;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.CsSource;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CsHabitComparisonTest {

    private static final SteamId ME = new SteamId("76561197960287930");
    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");

    @Test
    void ranksTheHabitsFurthestBehindThePlayersOfOwnMatchesFirst() {
        List<CsMatch> matches = IntStream.range(0, 10)
                .mapToObj(day -> match(
                        day,
                        Map.of(CsHabit.REFRAGS, 30.0, CsHabit.COUNTER_STRAFING, 75.0),
                        Map.of(CsHabit.REFRAGS, 50.0 + day % 2 * 10, CsHabit.COUNTER_STRAFING, 78.0 + day % 2 * 4)))
                .toList();

        CsHabitReport report = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW).report();

        assertThat(report.weaknesses())
                .extracting(CsHabitStanding::habit)
                .containsExactly(CsHabit.REFRAGS, CsHabit.COUNTER_STRAFING);
        CsHabitStanding refrags = report.weaknesses().getFirst();
        assertThat(refrags.you()).isEqualTo(30.0);
        assertThat(refrags.level()).isCloseTo(55.0, within(0.01));
        assertThat(refrags.pro()).isEmpty();
        assertThat(report.strengths()).isEmpty();
    }

    @Test
    void countsLowerValuesAsBetterWhereLessIsBetter() {
        List<CsMatch> matches = IntStream.range(0, 10)
                .mapToObj(day -> match(
                        day,
                        Map.of(CsHabit.REACTION_TIME, 450.0, CsHabit.UTILITY_ON_DEATH, 300.0),
                        Map.of(
                                CsHabit.REACTION_TIME,
                                600.0 + day % 2 * 40,
                                CsHabit.UTILITY_ON_DEATH,
                                150.0 + day % 2 * 20)))
                .toList();

        CsHabitReport report = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW).report();

        assertThat(report.strengths()).extracting(CsHabitStanding::habit).containsExactly(CsHabit.REACTION_TIME);
        assertThat(report.weaknesses()).extracting(CsHabitStanding::habit).containsExactly(CsHabit.UTILITY_ON_DEATH);
    }

    @Test
    void keepsFiveWeaknessesAndThreeStrengthsAtMost() {
        List<CsMatch> matches = IntStream.range(0, 10)
                .mapToObj(day -> {
                    Map<CsHabit, Double> mine = new java.util.EnumMap<>(CsHabit.class);
                    Map<CsHabit, Double> others = new java.util.EnumMap<>(CsHabit.class);
                    for (CsHabit habit : CsHabit.values()) {
                        mine.put(habit, 50.0);
                        others.put(habit, 50.0 + (habit.ordinal() % 2 == 0 ? 10 : -10) + day % 2 * 2);
                    }
                    return match(day, mine, others);
                })
                .toList();

        CsHabitReport report = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW).report();

        assertThat(report.weaknesses()).hasSize(5);
        assertThat(report.strengths()).hasSize(3);
    }

    @Test
    void comparesWithLevelTenPlayersOnlyWhenThereAreEnoughOfThem() {
        List<CsMatch> matches = IntStream.range(0, 10)
                .mapToObj(
                        day -> match(day, Map.of(CsHabit.REFRAGS, 30.0), Map.of(CsHabit.REFRAGS, 50.0 + day % 2 * 10)))
                .toList();
        List<CsScoutedPlayer> scouted = List.of(
                scouted("76561197960280001", 10, 60.0),
                scouted("76561197960280002", 10, 64.0),
                scouted("76561197960280003", 10, 62.0),
                scouted("76561197960280004", 8, 20.0));

        CsHabitReport report = new CsHabitComparison(new CsMatches(matches, ME), scouted, NOW).report();

        assertThat(report.proPlayers()).isEqualTo(3);
        assertThat(report.weaknesses().getFirst().pro())
                .hasValueSatisfying(pro -> assertThat(pro).isCloseTo(62.0, within(0.01)));
        CsHabitReport fewPros = new CsHabitComparison(new CsMatches(matches, ME), scouted.subList(0, 2), NOW).report();
        assertThat(fewPros.weaknesses().getFirst().pro()).isEmpty();
    }

    @Test
    void tellsWhetherTheLastThirtyDaysAreBetterThanBefore() {
        List<CsMatch> matches = new ArrayList<>();
        for (int day = 0; day < 10; day++) {
            double mine = day < 3 ? 40.0 : 20.0;
            matches.add(match(day * 10, Map.of(CsHabit.REFRAGS, mine), Map.of(CsHabit.REFRAGS, 50.0 + day % 2 * 10)));
        }

        CsHabitStanding refrags = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW)
                .report()
                .weaknesses()
                .getFirst();

        assertThat(refrags.trend()).isEqualTo(CsHabitTrend.IMPROVING);
        assertThat(refrags.recent()).hasSize(10).startsWith(20.0).endsWith(40.0);
    }

    @Test
    void saysNothingAboutTheTrendWithoutMatchesOnBothSidesOfTheMonth() {
        List<CsMatch> matches = IntStream.range(0, 10)
                .mapToObj(
                        day -> match(day, Map.of(CsHabit.REFRAGS, 30.0), Map.of(CsHabit.REFRAGS, 50.0 + day % 2 * 10)))
                .toList();

        CsHabitStanding refrags = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW)
                .report()
                .weaknesses()
                .getFirst();

        assertThat(refrags.trend()).isEqualTo(CsHabitTrend.UNKNOWN);
    }

    @Test
    void skipsHabitsReadInTooFewOwnMatches() {
        List<CsMatch> matches = IntStream.range(0, 4)
                .mapToObj(
                        day -> match(day, Map.of(CsHabit.REFRAGS, 30.0), Map.of(CsHabit.REFRAGS, 50.0 + day % 2 * 10)))
                .toList();

        CsHabitReport report = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW).report();

        assertThat(report.weaknesses()).isEmpty();
        assertThat(report.strengths()).isEmpty();
    }

    @Test
    void leavesOutMatchesWhereTheHabitWasNotRead() {
        List<CsMatch> matches = new ArrayList<>(IntStream.range(0, 6)
                .mapToObj(
                        day -> match(day, Map.of(CsHabit.REFRAGS, 30.0), Map.of(CsHabit.REFRAGS, 50.0 + day % 2 * 10)))
                .toList());
        matches.add(match(7, Map.of(), Map.of()));

        CsHabitStanding refrags = new CsHabitComparison(new CsMatches(matches, ME), List.of(), NOW)
                .report()
                .weaknesses()
                .getFirst();

        assertThat(refrags.you()).isEqualTo(30.0);
        assertThat(refrags.recent()).hasSize(6);
    }

    private CsMatch match(int daysAgo, Map<CsHabit, Double> mine, Map<CsHabit, Double> others) {
        List<CsMatchPlayer> players = new ArrayList<>();
        players.add(player(ME, 2, mine));
        for (int index = 1; index <= 9; index++) {
            players.add(player(new SteamId("7656119796028" + (7930 + index)), index < 5 ? 2 : 3, others));
        }
        return new CsMatch(
                "m" + daysAgo,
                NOW.minus(Duration.ofDays(daysAgo)),
                CsSource.PREMIER,
                "Mirage",
                Optional.empty(),
                Map.of(2, 13, 3, 9),
                players);
    }

    private CsMatchPlayer player(SteamId steamId, int team, Map<CsHabit, Double> habits) {
        return new CsMatchPlayer(
                steamId, "gracz", team, 20, 15, 4, 80, 8, new CsMultikills(0, 0, 0), 2, new CsHabitReadings(habits));
    }

    private CsScoutedPlayer scouted(String steamId, int level, double refrags) {
        return new CsScoutedPlayer(
                new SteamId(steamId),
                Optional.of(level),
                new CsHabitReadings(Map.of(CsHabit.REFRAGS, refrags)),
                List.of(),
                NOW);
    }
}
