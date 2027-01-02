package com.sladamos.sport.application.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolItem;
import com.sladamos.sport.domain.games.lol.LolItemKind;
import com.sladamos.sport.domain.games.lol.LolLine;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolLivePlayer;
import com.sladamos.sport.domain.games.lol.LolMastery;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolRunePage;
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
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final SportLolService sportLolService = new SportLolService(
            fakeGames,
            fakeGames,
            fakeGames,
            fakeGames,
            new LolViewMapper(fakeGames),
            new SportLolBuildService(
                    fakeGames, fakeGames, fakeGames, fakeGames, fakeGames, new LolBuildViewMapper(fakeGames), clock),
            clock);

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
                        List.of(new LolLivePlayer(SMURF, "Chomik#2137", 222, 100, 29, List.of(4, 14)))));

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
    void showsTheBuildOfTheBestPlayersNextToARankedGame() {
        fakeGames.catalogueItems.put(6672, new LolItem(6672, LolItemKind.OFFENSIVE, true));
        fakeGames.catalogueItems.put(3031, new LolItem(3031, LolItemKind.OFFENSIVE, true));
        fakeGames.catalogueItems.put(3094, new LolItem(3094, LolItemKind.OFFENSIVE, true));
        fakeGames.catalogueItems.put(3006, new LolItem(3006, LolItemKind.BOOTS, true));
        for (int index = 0; index < 3; index++) {
            fakeGames.proGames.add(proGame("EUW1_" + index));
        }
        fakeGames.games.put(
                "other",
                List.of(game("EUN1_3", MAIN, 1, LolQueue.SOLO, true), game("EUN1_4", MAIN, 1, LolQueue.ARAM, true)));

        LolBuildAdviceView build =
                sportLolService.game("EUN1_3", LolServer.EUNE).build();

        assertThat(build.games()).isEqualTo(3);
        assertThat(build.you().name()).isEqualTo("Champion 222");
        assertThat(build.rival()).isNull();
        assertThat(build.builds().getFirst().items())
                .extracting(LolItemView::name)
                .containsExactly("Item 6672", "Item 3031", "Item 3094");
        assertThat(build.builds().getFirst().boots().picture()).isEqualTo("item/3006");
        assertThat(build.yours().items())
                .containsExactly(new LolCheckedItemView(new LolItemView(6672, "Item 6672", "item/6672"), true));
        assertThat(build.runes().getFirst().shards())
                .extracting(LolRuneView::picture)
                .containsExactly("shard/5005");
        assertThat(build.skillOrder()).containsExactly("Q", "E", "W");
        assertThat(build.firstSkills()).containsExactly("Q", "E", "Q");
        assertThat(sportLolService.game("EUN1_4", LolServer.EUNE).build()).isNull();
    }

    @Test
    void guessesTheRolesOfTheGameBeingPlayedForItsBuild() {
        fakeGames.proGames.add(proGame("EUW1_1"));
        fakeGames.liveGames.put(
                MAIN,
                new LolLiveGame(
                        LolQueue.FLEX,
                        NOW.minus(Duration.ofMinutes(3)),
                        List.of(
                                new LolLivePlayer(MAIN, "Sladamos#EUNE", 222, 100, 4568, List.of(4, 7)),
                                new LolLivePlayer("a-1", "A#1", 64, 100, 1, List.of(4, 11)),
                                new LolLivePlayer("a-2", "A#2", 103, 100, 1, List.of(4, 14)),
                                new LolLivePlayer("a-3", "A#3", 164, 100, 1, List.of(4, 12)),
                                new LolLivePlayer("a-4", "A#4", 412, 100, 1, List.of(4, 3)),
                                new LolLivePlayer("e-1", "E#1", 51, 200, 1, List.of(4, 7)),
                                new LolLivePlayer("e-2", "E#2", 121, 200, 1, List.of(4, 11)),
                                new LolLivePlayer("e-3", "E#3", 7, 200, 1, List.of(4, 14)),
                                new LolLivePlayer("e-4", "E#4", 122, 200, 1, List.of(4, 12)),
                                new LolLivePlayer("e-5", "E#5", 117, 200, 1, List.of(4, 3)))));

        LolBuildAdviceView build =
                sportLolService.live(new RiotId("sladamos#eune")).build();

        assertThat(build.games()).isEqualTo(1);
        assertThat(build.position()).isEqualTo("BOTTOM");
        assertThat(build.rival().championId()).isEqualTo(51);
        assertThat(build.yours()).isNull();
    }

    private LolProGame proGame(String id) {
        return new LolProGame(
                id,
                "16.24",
                LolProServer.EUW,
                NOW,
                List.of(
                        new LolProPlayer(
                                222,
                                "BOTTOM",
                                100,
                                true,
                                List.of(6672, 3006, 3031, 3094),
                                List.of(1055, 2003),
                                List.of(4, 7),
                                new LolRunePage(8000, List.of(8008), 8100, List.of(8139), List.of(5005)),
                                "131213"),
                        new LolProPlayer(51, "BOTTOM", 200, false, List.of(), List.of(), List.of(4, 7), null, "")));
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
                                new LolLivePlayer(MAIN, "Sladamos#EUNE", 222, 100, 4568, List.of(4, 14)),
                                new LolLivePlayer("puuid-enemy", "Drakon#EUW", 412, 200, 7, List.of(4, 14)))));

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
