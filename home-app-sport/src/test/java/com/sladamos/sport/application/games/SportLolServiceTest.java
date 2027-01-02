package com.sladamos.sport.application.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLine;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolLivePlayer;
import com.sladamos.sport.domain.games.lol.LolMastery;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import com.sladamos.sport.domain.games.lol.LolTier;
import com.sladamos.sport.domain.games.lol.RiotId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SportLolServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final String MAIN = "puuid-main";
    private static final String SMURF = "puuid-smurf";
    private static final LolRank SOLO = new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 83, 41, 37);

    private final FakeGames fakeGames = new FakeGames();
    private final SportLolService sportLolService = new SportLolService(
            fakeGames, fakeGames, fakeGames, fakeGames, new LolViewMapper(fakeGames), Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void connect() {
        fakeGames.keys = new GameKeys(Map.of(GameKey.RIOT, "RGAPI-abc-12345"));
        fakeGames.lolAccounts = new ArrayList<>(List.of(
                new LolAccount(new RiotId("Sladamos#EUNE"), LolServer.EUNE),
                new LolAccount(new RiotId("Chomik#2137"), LolServer.EUW),
                new LolAccount(new RiotId("Gone#EUW"), LolServer.EUW)));
        fakeGames.summoners.put("Sladamos#EUNE", new LolSummoner(MAIN, 4568, 312));
        fakeGames.summoners.put("Chomik#2137", new LolSummoner(SMURF, 29, 41));
        fakeGames.ranks.put(MAIN, List.of(SOLO));
    }

    @Test
    void asksForTheRiotKeyFirst() {
        fakeGames.keys = new GameKeys(Map.of());

        assertThatThrownBy(sportLolService::read).hasMessage("sport.games.noRiotKey");
    }

    @Test
    void readsEveryAccountAndTellsWhichOneRiotDoesNotKnow() {
        fakeGames.liveGames.put(
                SMURF,
                new LolLiveGame(
                        LolQueue.ARAM,
                        NOW.minus(Duration.ofMinutes(14)),
                        List.of(new LolLivePlayer(SMURF, "Chomik#2137", 222, 100, 29))));

        LolView view = sportLolService.read();

        assertThat(view.accounts())
                .extracting(LolAccountStateView::riotId)
                .containsExactly("Sladamos#EUNE", "Chomik#2137", "Gone#EUW");
        LolAccountStateView main = view.accounts().getFirst();
        assertThat(main.icon()).isEqualTo("icon/4568");
        assertThat(main.level()).isEqualTo(312);
        assertThat(main.ranks())
                .containsExactly(new LolRankView(LolQueue.SOLO, LolTier.GOLD, "III", 83, 41, 37, "crest/GOLD"));
        assertThat(main.live()).isNull();
        assertThat(main.problem()).isNull();
        LolLiveView live = view.accounts().get(1).live();
        assertThat(live.queue()).isEqualTo(LolQueue.ARAM);
        assertThat(live.champion()).isEqualTo("Champion 222");
        assertThat(live.championPicture()).isEqualTo("champion/222");
        LolAccountStateView gone = view.accounts().getLast();
        assertThat(gone.problem()).isEqualTo("sport.games.noRiotAccount");
        assertThat(gone.ranks()).isEmpty();
    }

    @Test
    void mergesTheGamesOfAllAccountsNewestFirstWithPointsBadgesAndAllies() {
        fakeGames.rankSnapshots.add(new LolRankSnapshot(
                MAIN, NOW.minus(Duration.ofHours(5)), new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 62, 40, 37)));
        fakeGames.games.put(MAIN, List.of(game("EUN1_2", MAIN, 4, LolQueue.SOLO, true)));
        fakeGames.games.put(SMURF, List.of(game("EUW1_1", SMURF, 6, LolQueue.ARAM, false)));

        LolView view = sportLolService.read();

        assertThat(view.games()).extracting(LolGameView::id).containsExactly("EUN1_2", "EUW1_1");
        LolGameView solo = view.games().getFirst();
        assertThat(solo.riotId()).isEqualTo("Sladamos#EUNE");
        assertThat(solo.server()).isEqualTo(LolServer.EUNE);
        assertThat(solo.points()).isEqualTo(21);
        assertThat(solo.champion()).isEqualTo("Champion 222");
        assertThat(solo.championPicture()).isEqualTo("champion/222");
        assertThat(solo.splash()).isEqualTo("splash/222");
        assertThat(solo.kills()).isEqualTo(12);
        assertThat(solo.minions()).isEqualTo(231);
        assertThat(solo.badge()).isEqualTo(LolBadge.MVP);
        assertThat(solo.multikill()).isEqualTo(LolMultikill.QUADRA);
        assertThat(solo.mates()).containsExactly(new LolMateView("Kuba#EUNE", "icon/7"));
        LolGameView aram = view.games().getLast();
        assertThat(aram.points()).isNull();
        assertThat(aram.badge()).isEqualTo(LolBadge.ACE);
        assertThat(view.rankHistory()).extracting(LolRankPointView::points).containsExactly(62, 83);
        assertThat(view.rankHistory())
                .allSatisfy(point -> assertThat(point.riotId()).isEqualTo("Sladamos#EUNE"));
    }

    @Test
    void keepsARankReadOnlyWhenItChanged() {
        sportLolService.read();
        sportLolService.read();

        assertThat(fakeGames.rankSnapshots).singleElement().satisfies(snapshot -> {
            assertThat(snapshot.puuid()).isEqualTo(MAIN);
            assertThat(snapshot.at()).isEqualTo(NOW);
            assertThat(snapshot.rank()).isEqualTo(SOLO);
        });
    }

    @Test
    void listsTheBestMasteriesOfAllAccounts() {
        fakeGames.masteries.put(MAIN, List.of(new LolMastery(222, 31, 412000), new LolMastery(412, 12, 90000)));
        fakeGames.masteries.put(SMURF, List.of(new LolMastery(99, 20, 200000)));

        LolView view = sportLolService.read();

        assertThat(view.masteries()).extracting(LolMasteryView::points).containsExactly(412000, 200000, 90000);
        assertThat(view.masteries().getFirst())
                .isEqualTo(new LolMasteryView("Sladamos#EUNE", "Champion 222", "champion/222", 31, 412000));
    }

    @Test
    void showsBothTeamsOfAGameWithTheirRanks() {
        fakeGames.games.put(MAIN, List.of(game("EUN1_2", MAIN, 4, LolQueue.SOLO, true)));
        fakeGames.ranks.put(
                "puuid-kuba",
                List.of(
                        new LolRank(LolQueue.FLEX, LolTier.SILVER, "I", 5, 1, 1),
                        new LolRank(LolQueue.SOLO, LolTier.PLATINUM, "IV", 10, 30, 30)));

        LolMatchView match = sportLolService.game("EUN1_2", LolServer.EUNE);

        assertThat(match.splash()).isEqualTo("splash/222");
        assertThat(match.players())
                .extracting(LolMatchPlayerView::riotId)
                .containsExactly("Sladamos#EUNE", "Kuba#EUNE", "Drakon#EUW");
        LolMatchPlayerView me = match.players().getFirst();
        assertThat(me.own()).isTrue();
        assertThat(me.items()).containsExactly("item/3006", "item/6672");
        assertThat(me.spells()).containsExactly("spell/4", "spell/7");
        assertThat(me.keystone()).isEqualTo("rune/8008");
        assertThat(me.rank().tier()).isEqualTo(LolTier.GOLD);
        assertThat(match.players().get(1).rank().tier()).isEqualTo(LolTier.PLATINUM);
        assertThat(match.players().getLast().rank()).isNull();
        assertThat(match.players().getLast().win()).isFalse();
    }

    @Test
    void tellsWhenAGameIsUnknown() {
        assertThatThrownBy(() -> sportLolService.game("EUN1_404", LolServer.EUNE))
                .hasMessage("sport.games.noLolGame");
    }

    @Test
    void showsTheGameBeingPlayedWithRanksAndSeasonWins() {
        fakeGames.liveGames.put(
                MAIN,
                new LolLiveGame(
                        LolQueue.SOLO,
                        NOW.minus(Duration.ofMinutes(3)),
                        List.of(
                                new LolLivePlayer(MAIN, "Sladamos#EUNE", 222, 100, 4568),
                                new LolLivePlayer("puuid-enemy", "Drakon#EUW", 412, 200, 7))));

        LolLiveGameView live = sportLolService.live(new RiotId("sladamos#eune"));

        assertThat(live.riotId()).isEqualTo("Sladamos#EUNE");
        assertThat(live.players()).extracting(LolLivePlayerView::riotId).containsExactly("Sladamos#EUNE", "Drakon#EUW");
        LolLivePlayerView me = live.players().getFirst();
        assertThat(me.own()).isTrue();
        assertThat(me.rank().division()).isEqualTo("III");
        assertThat(me.winShare()).isEqualTo(53);
        assertThat(live.players().getLast().rank()).isNull();
        assertThat(live.players().getLast().winShare()).isNull();
    }

    @Test
    void tellsWhenTheAccountIsNotPlaying() {
        assertThatThrownBy(() -> sportLolService.live(new RiotId("Sladamos#EUNE")))
                .hasMessage("sport.games.notPlaying");
        assertThatThrownBy(() -> sportLolService.live(new RiotId("Nobody#EUNE")))
                .hasMessage("sport.games.noRiotAccount");
    }

    private LolGame game(String id, String puuid, int hoursAgo, LolQueue queue, boolean win) {
        LolParticipant me = new LolParticipant(
                puuid,
                puuid.equals(MAIN) ? "Sladamos#EUNE" : "Chomik#2137",
                4568,
                222,
                100,
                win,
                "BOTTOM",
                new LolLine(12, 3, 9, 231, 28500, 21),
                List.of(3006, 6672),
                List.of(4, 7),
                8008,
                4);
        LolParticipant ally = new LolParticipant(
                "puuid-kuba",
                "Kuba#EUNE",
                7,
                412,
                100,
                win,
                "UTILITY",
                new LolLine(1, 8, 4, 30, 6000, 60),
                List.of(),
                List.of(),
                0,
                1);
        LolParticipant enemy = new LolParticipant(
                "puuid-enemy",
                "Drakon#EUW",
                9,
                99,
                200,
                !win,
                "MIDDLE",
                new LolLine(2, 6, 1, 150, 9000, 10),
                List.of(),
                List.of(),
                0,
                1);
        return new LolGame(id, NOW.minus(Duration.ofHours(hoursAgo)), queue, 1800, List.of(me, ally, enemy));
    }
}
