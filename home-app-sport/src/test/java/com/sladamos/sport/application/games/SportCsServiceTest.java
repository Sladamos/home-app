package com.sladamos.sport.application.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.cs.CsHabit;
import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsLifetime;
import com.sladamos.sport.domain.games.cs.CsMatch;
import com.sladamos.sport.domain.games.cs.CsMatchPlayer;
import com.sladamos.sport.domain.games.cs.CsMultikills;
import com.sladamos.sport.domain.games.cs.CsOutcome;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.CsSkills;
import com.sladamos.sport.domain.games.cs.CsSnapshot;
import com.sladamos.sport.domain.games.cs.CsSource;
import com.sladamos.sport.domain.games.cs.CsWeaponKills;
import com.sladamos.sport.domain.games.cs.LeetifyRecord;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPerson;
import com.sladamos.sport.domain.games.cs.SteamRecord;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SportCsServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final SteamId ME = new SteamId("76561197960287930");
    private static final SteamId OLA = new SteamId("76561197960287931");
    private static final SteamId RIVAL = new SteamId("76561197960287932");
    private static final CsLifetime LIFETIME = new CsLifetime(
            1100,
            1000,
            500,
            300,
            6000,
            400,
            90000,
            17000,
            900000,
            80,
            30,
            List.of(new CsWeaponKills("AWP", 100), new CsWeaponKills("AK-47", 600)));

    private final FakeGames fakeGames = new FakeGames();
    private final SportCsService sportCsService = new SportCsService(
            fakeGames,
            fakeGames,
            fakeGames,
            fakeGames,
            fakeGames,
            fakeGames,
            new CsViewMapper(),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void connect() {
        fakeGames.steamId = Optional.of(ME);
        fakeGames.keys = new GameKeys(Map.of(GameKey.STEAM, "STEAM0123456789"));
        fakeGames.steamRecord =
                new SteamRecord(new SteamPerson(ME, "Sladamos", "avatars/me.jpg"), 1864.0, 23.5, Optional.of(LIFETIME));
        fakeGames.people.add(new SteamPerson(ME, "Sladamos", "avatars/me.jpg"));
        fakeGames.people.add(new SteamPerson(OLA, "olka", "avatars/ola.jpg"));
    }

    @Test
    void asksForTheProfileAndTheSteamKeyFirst() {
        fakeGames.steamId = Optional.empty();
        assertThatThrownBy(sportCsService::read).hasMessage("sport.games.noCsAccount");

        fakeGames.steamId = Optional.of(ME);
        fakeGames.keys = new GameKeys(Map.of());
        assertThatThrownBy(sportCsService::read).hasMessage("sport.games.noSteamKey");
    }

    @Test
    void readsTheProfileAndLifetimeWithoutLeetify() {
        CsView view = sportCsService.read();

        assertThat(view.readAt()).isEqualTo(NOW);
        assertThat(view.profile()).isEqualTo(new CsProfileView(ME.value(), "Sladamos", "avatars/me.jpg", 1864.0, 23.5));
        assertThat(view.lifetime().kills()).isEqualTo(1100);
        assertThat(view.weapons()).extracting(CsWeaponView::weapon).containsExactly("AK-47", "AWP");
        assertThat(view.ranks()).isNull();
        assertThat(view.matches()).isEmpty();
        assertThat(view.leetifyKnows()).isFalse();
        assertThat(fakeGames.askedKeys).containsExactly("STEAM0123456789");
    }

    @Test
    void readsRanksAndMatchesNewestFirstWithEveryPlayer() {
        fakeGames.keys = new GameKeys(Map.of(GameKey.STEAM, "STEAM0123456789", GameKey.LEETIFY, "leetify-key-1"));
        fakeGames.leetifyRecord = Optional.of(new LeetifyRecord(
                Optional.of(15100),
                Optional.of(6),
                Optional.of(1321),
                Optional.of(new CsSkills(61.5, 48.2, 39.9, 0.12, -0.03)),
                List.of(
                        match("p1", 0, Optional.of(15230), 13, 9),
                        match("p2", 1, Optional.of(15100), 7, 13),
                        match("p3", 2, Optional.empty(), 13, 13))));

        CsView view = sportCsService.read();

        assertThat(view.leetifyKnows()).isTrue();
        assertThat(view.ranks())
                .isEqualTo(new CsRanksView(15100, 15230, 6, 1321, new CsSkillsView(61.5, 48.2, 39.9, 0.12, -0.03)));
        assertThat(view.matches()).extracting(CsMatchView::id).containsExactly("p3", "p2", "p1");
        CsMatchView lost = view.matches().get(1);
        assertThat(lost.outcome()).isEqualTo(CsOutcome.LOSS);
        assertThat(lost.ownScore()).isEqualTo(7);
        assertThat(lost.otherScore()).isEqualTo(13);
        assertThat(lost.kills()).isEqualTo(20);
        assertThat(lost.damagePerRound()).isEqualTo(85);
        assertThat(lost.headshotShare()).isEqualTo(40);
        assertThat(lost.rank()).isEqualTo(15100);
        assertThat(lost.rankChange()).isEqualTo(-130);
        assertThat(view.matches().get(2).rankChange()).isNull();
        assertThat(view.matches().getFirst().outcome()).isEqualTo(CsOutcome.TIE);
        assertThat(lost.players()).extracting(CsPlayerView::name).containsExactly("Sladamos", "olka", "rival");
        CsPlayerView ola = lost.players().get(1);
        assertThat(ola.avatar()).isEqualTo("avatars/ola.jpg");
        assertThat(ola.ally()).isTrue();
        assertThat(ola.mate()).isTrue();
        assertThat(lost.players().getFirst().own()).isTrue();
        CsPlayerView rival = lost.players().get(2);
        assertThat(rival.ally()).isFalse();
        assertThat(rival.avatar()).isEmpty();
        assertThat(view.mates()).singleElement().satisfies(mate -> {
            assertThat(mate.name()).isEqualTo("olka");
            assertThat(mate.avatar()).isEqualTo("avatars/ola.jpg");
            assertThat(mate.matches()).isEqualTo(3);
            assertThat(mate.wins()).isEqualTo(1);
        });
        assertThat(view.multikills()).isEqualTo(new CsMultikillsView(6, 3, 0));
    }

    @Test
    void comparesTheLifetimeKillsPerDeathWithAMonthAgoAndKeepsNewReadsOnly() {
        fakeGames.csSnapshots.add(new CsSnapshot(NOW.minus(Duration.ofDays(40)), 900, 1000));
        fakeGames.csSnapshots.add(new CsSnapshot(NOW.minus(Duration.ofDays(20)), 1000, 1000));

        CsView view = sportCsService.read();

        assertThat(view.killsPerDeathChange()).isEqualTo(0.2);
        assertThat(fakeGames.csSnapshots).hasSize(3).last().isEqualTo(new CsSnapshot(NOW, 1100, 1000));

        sportCsService.read();
        assertThat(fakeGames.csSnapshots).hasSize(3);
    }

    @Test
    void comparesOwnHabitsWithThePlayersOfOwnMatchesAndThePros() {
        fakeGames.keys = new GameKeys(Map.of(GameKey.STEAM, "STEAM0123456789", GameKey.LEETIFY, "leetify-key-1"));
        List<CsMatch> matches = java.util.stream.IntStream.range(0, 6)
                .mapToObj(index -> new CsMatch(
                        "h" + index,
                        NOW.minus(Duration.ofDays(index)),
                        CsSource.PREMIER,
                        "Mirage",
                        Optional.empty(),
                        Map.of(2, 13, 3, 9),
                        java.util.stream.IntStream.range(0, 10)
                                .mapToObj(player -> new CsMatchPlayer(
                                        player == 0 ? ME : new SteamId("765611979602879" + (40 + player)),
                                        "gracz",
                                        player < 5 ? 2 : 3,
                                        20,
                                        15,
                                        4,
                                        80,
                                        8,
                                        new CsMultikills(0, 0, 0),
                                        1,
                                        new CsHabitReadings(
                                                Map.of(CsHabit.REFRAGS, player == 0 ? 30.0 : 50.0 + player % 2 * 10))))
                                .toList()))
                .toList();
        fakeGames.leetifyRecord = Optional.of(
                new LeetifyRecord(Optional.empty(), Optional.of(6), Optional.empty(), Optional.empty(), matches));
        java.util.stream.IntStream.range(0, 3)
                .forEach(index -> fakeGames.scouted.add(new CsScoutedPlayer(
                        new SteamId("765611979600000" + (10 + index)),
                        Optional.of(10),
                        new CsHabitReadings(Map.of(CsHabit.REFRAGS, 61.0)),
                        List.of(),
                        NOW)));

        CsView view = sportCsService.read();

        assertThat(view.habits().proPlayers()).isEqualTo(3);
        assertThat(view.habits().weaknesses()).singleElement().satisfies(refrags -> {
            assertThat(refrags.habit()).isEqualTo("REFRAGS");
            assertThat(refrags.you()).isEqualTo(30.0);
            assertThat(refrags.level()).isEqualTo(55.56);
            assertThat(refrags.pro()).isEqualTo(61.0);
            assertThat(refrags.lowest()).isZero();
            assertThat(refrags.highest()).isEqualTo(100.0);
            assertThat(refrags.lowerIsBetter()).isFalse();
            assertThat(refrags.trend()).isEqualTo("UNKNOWN");
            assertThat(refrags.recent()).hasSize(6);
        });
        assertThat(fakeGames.seeds).hasSize(9).doesNotContain(ME);
    }

    @Test
    void leavesTheChangeEmptyWithoutAnOldEnoughRead() {
        assertThat(sportCsService.read().killsPerDeathChange()).isNull();
    }

    private CsMatch match(String id, int hours, Optional<Integer> rank, int own, int other) {
        List<CsMatchPlayer> players = List.of(
                new CsMatchPlayer(
                        ME, "Sladamos", 2, 20, 15, 4, 85.4, 8, new CsMultikills(2, 1, 0), 3, CsHabitReadings.NONE),
                new CsMatchPlayer(OLA, "olka", 2, 14, 16, 2, 70, 5, new CsMultikills(1, 0, 0), 1, CsHabitReadings.NONE),
                new CsMatchPlayer(
                        RIVAL, "rival", 3, 25, 12, 1, 99, 11, new CsMultikills(3, 1, 1), 5, CsHabitReadings.NONE));
        return new CsMatch(
                id,
                NOW.minus(Duration.ofHours(10 - hours)),
                CsSource.PREMIER,
                "Mirage",
                rank,
                Map.of(2, own, 3, other),
                players);
    }
}
