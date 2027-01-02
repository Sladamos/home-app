package com.sladamos.sport.application.games;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.cs.CsHabit;
import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.LeetifyProfile;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SportCsScoutServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final SteamId SEED = new SteamId("76561197960287941");
    private static final SteamId MATE = new SteamId("76561197960287942");
    private static final SteamId LOBBY = new SteamId("76561197960287943");

    private final FakeGames fakeGames = new FakeGames();
    private final SportCsScoutService sportCsScoutService =
            new SportCsScoutService(fakeGames, fakeGames, fakeGames, Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void connect() {
        fakeGames.keys = new GameKeys(Map.of(GameKey.LEETIFY, "leetify-key-1"));
        fakeGames.seeds.add(SEED);
    }

    @Test
    void readsTheNextPlayerAndKeepsTheLevelHabitsAndTeammates() {
        CsHabitReadings habits = new CsHabitReadings(Map.of(CsHabit.REFRAGS, 57.3));
        fakeGames.profiles.put(SEED, new LeetifyProfile(SEED, Optional.of(6), false, habits, List.of(MATE)));

        sportCsScoutService.scoutNext();

        assertThat(fakeGames.scouted)
                .containsExactly(new CsScoutedPlayer(SEED, Optional.of(6), habits, List.of(MATE), NOW));
        assertThat(fakeGames.askedKeys).containsOnly("leetify-key-1");
    }

    @Test
    void addsThePlayersOfTheMatchesOfHighLevelPlayers() {
        fakeGames.profiles.put(
                SEED, new LeetifyProfile(SEED, Optional.of(9), false, CsHabitReadings.NONE, List.of(MATE)));
        fakeGames.lobbies.put(SEED, List.of(LOBBY, MATE));

        sportCsScoutService.scoutNext();

        assertThat(fakeGames.scouted.getFirst().teammates()).containsExactly(MATE, LOBBY);
    }

    @Test
    void remembersAnUnknownOrBannedPlayerWithoutHabitsSoItIsNotAskedAgain() {
        fakeGames.profiles.put(
                SEED,
                new LeetifyProfile(
                        SEED,
                        Optional.of(10),
                        true,
                        new CsHabitReadings(Map.of(CsHabit.REFRAGS, 90.0)),
                        List.of(MATE)));
        sportCsScoutService.scoutNext();
        sportCsScoutService.scoutNext();

        assertThat(fakeGames.scouted).first().satisfies(banned -> {
            assertThat(banned.pro()).isFalse();
            assertThat(banned.habits().values()).isEmpty();
        });
        assertThat(fakeGames.askedProfiles).containsExactly(SEED);
    }

    @Test
    void asksNothingWithoutTheLeetifyKey() {
        fakeGames.keys = new GameKeys(Map.of());

        sportCsScoutService.scoutNext();

        assertThat(fakeGames.askedProfiles).isEmpty();
        assertThat(fakeGames.scouted).isEmpty();
    }
}
