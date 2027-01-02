package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolLine;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolMastery;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolPlayerRef;
import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import com.sladamos.sport.domain.games.lol.LolTier;
import com.sladamos.sport.domain.games.lol.RiotId;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class RiotWebPlayerTest {

    private static final String KEY = "RGAPI-test-key-123";
    private static final String PUUID = "puuid-me";
    private static final LolPlayerRef ME = new LolPlayerRef(PUUID, LolServer.EUNE);
    private static final String IDS = "/europe/lol/match/v5/matches/by-puuid/" + PUUID + "/ids?start=0&count=20";

    @TempDir
    private Path directory;

    private FakeGameServer server;
    private RiotWebPlayer riotWebPlayer;

    @BeforeEach
    void start() throws IOException {
        server = new FakeGameServer();
        riotWebPlayer = playerOver(server.properties(directory));
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void findsTheAccountAndTheSummonerOnItsServer() {
        server.answer(
                "/europe/riot/account/v1/accounts/by-riot-id/Pan%20Kotlet/EUNE",
                "{\"puuid\":\"" + PUUID + "\",\"gameName\":\"Pan Kotlet\",\"tagLine\":\"EUNE\"}");
        server.answer(
                "/eun1/lol/summoner/v4/summoners/by-puuid/" + PUUID,
                "{\"puuid\":\"" + PUUID + "\",\"profileIconId\":4568,\"summonerLevel\":312}");

        LolSummoner summoner =
                riotWebPlayer.summoner(new LolAccount(new RiotId("Pan Kotlet#EUNE"), LolServer.EUNE), KEY);

        assertThat(summoner).isEqualTo(new LolSummoner(PUUID, 4568, 312));
        assertThat(server.keys()).containsOnly(KEY);
    }

    @Test
    void tellsWhenNoAccountHasTheRiotId() {
        server.fail("/europe/riot/account/v1/accounts/by-riot-id/Nobody/EUW", 404);

        assertThatThrownBy(() -> riotWebPlayer.summoner(new LolAccount(new RiotId("Nobody#EUW"), LolServer.EUW), KEY))
                .hasMessage("sport.games.noRiotAccount");
    }

    @Test
    void readsSoloAndFlexRanks() {
        server.answer(
                "/eun1/lol/league/v4/entries/by-puuid/" + PUUID,
                "[{\"queueType\":\"RANKED_FLEX_SR\",\"tier\":\"SILVER\",\"rank\":\"I\",\"leaguePoints\":40,"
                        + "\"wins\":8,\"losses\":6},{\"queueType\":\"RANKED_SOLO_5x5\",\"tier\":\"GOLD\","
                        + "\"rank\":\"III\",\"leaguePoints\":83,\"wins\":41,\"losses\":37},"
                        + "{\"queueType\":\"CHERRY\",\"tier\":\"GOLD\",\"rank\":\"I\",\"leaguePoints\":1}]");

        assertThat(riotWebPlayer.ranks(ME, KEY))
                .containsExactly(
                        new LolRank(LolQueue.FLEX, LolTier.SILVER, "I", 40, 8, 6),
                        new LolRank(LolQueue.SOLO, LolTier.GOLD, "III", 83, 41, 37));
    }

    @Test
    void readsTheLastGamesAndAsksForEachOnlyOnce() {
        server.answer(IDS, "[\"EUN1_2\",\"EUN1_1\"]");
        server.answer("/europe/lol/match/v5/matches/EUN1_2", game("EUN1_2", 420, "1735754400000"));
        server.answer("/europe/lol/match/v5/matches/EUN1_1", game("EUN1_1", 450, "1735668000000"));

        List<LolGame> games = riotWebPlayer.games(ME, KEY);
        List<LolGame> again = playerOver(server.properties(directory)).games(ME, KEY);

        assertThat(games).extracting(LolGame::id).containsExactly("EUN1_2", "EUN1_1");
        assertThat(again).isEqualTo(games);
        assertThat(server.questions().stream().filter(asked -> asked.endsWith("EUN1_2")))
                .hasSize(1);
        LolGame solo = games.getFirst();
        assertThat(solo.queue()).isEqualTo(LolQueue.SOLO);
        assertThat(solo.playedAt()).isEqualTo(Instant.ofEpochMilli(1735754400000L));
        assertThat(solo.seconds()).isEqualTo(1860);
        assertThat(games.getLast().queue()).isEqualTo(LolQueue.ARAM);
        LolParticipant me = solo.participantOf(PUUID).orElseThrow();
        assertThat(me.riotId()).isEqualTo("Sladamos#EUNE");
        assertThat(me.championId()).isEqualTo(222);
        assertThat(me.win()).isTrue();
        assertThat(me.position()).isEqualTo("BOTTOM");
        assertThat(me.line()).isEqualTo(new LolLine(12, 3, 9, 231, 28500, 21));
        assertThat(me.items()).containsExactly(3006, 6672, 3031);
        assertThat(me.spells()).containsExactly(4, 7);
        assertThat(me.keystone()).isEqualTo(8008);
        assertThat(me.largestMultiKill()).isEqualTo(4);
        assertThat(solo.participants()).hasSize(2);
    }

    @Test
    void refusesAGameIdThatIsNotOneOfRiots() {
        assertThat(riotWebPlayer.game("../keys", KEY)).isEmpty();
        assertThat(server.questions()).isEmpty();
    }

    @Test
    void readsTheTopMasteriesAndTheGameBeingPlayed() {
        server.answer(
                "/eun1/lol/champion-mastery/v4/champion-masteries/by-puuid/" + PUUID + "/top?count=5",
                "[{\"championId\":222,\"championLevel\":31,\"championPoints\":412000}]");
        server.answer(
                "/eun1/lol/spectator/v5/active-games/by-summoner/" + PUUID,
                "{\"gameQueueConfigId\":450,\"gameStartTime\":1735754400000,\"participants\":["
                        + "{\"puuid\":\"" + PUUID + "\",\"riotId\":\"Sladamos#EUNE\",\"championId\":222,"
                        + "\"teamId\":100,\"profileIconId\":4568}]}");

        assertThat(riotWebPlayer.masteries(ME, KEY)).containsExactly(new LolMastery(222, 31, 412000));
        LolLiveGame live = riotWebPlayer.liveGame(ME, KEY).orElseThrow();
        assertThat(live.queue()).isEqualTo(LolQueue.ARAM);
        assertThat(live.startedAt()).isEqualTo(Instant.ofEpochMilli(1735754400000L));
        assertThat(live.players()).singleElement().satisfies(player -> {
            assertThat(player.riotId()).isEqualTo("Sladamos#EUNE");
            assertThat(player.championId()).isEqualTo(222);
        });
    }

    @Test
    void readsNoGameWhenThePlayerIsNotPlaying() {
        server.fail("/eun1/lol/spectator/v5/active-games/by-summoner/" + PUUID, 404);

        assertThat(riotWebPlayer.liveGame(ME, KEY)).isEmpty();
    }

    @Test
    void tellsAboutAWrongKeyTooManyQuestionsAndAnUnreachableRiot() {
        String ranks = "/eun1/lol/league/v4/entries/by-puuid/" + PUUID;
        server.fail(ranks, 403);
        assertThatThrownBy(() -> riotWebPlayer.ranks(ME, KEY)).hasMessage("sport.games.riotKey");
        server.fail(ranks, 401);
        assertThatThrownBy(() -> riotWebPlayer.ranks(ME, KEY)).hasMessage("sport.games.riotKey");
        server.fail(ranks, 429);
        assertThatThrownBy(() -> riotWebPlayer.ranks(ME, KEY)).hasMessage("sport.games.riotBusy");
        server.fail(ranks, 503);
        assertThatThrownBy(() -> riotWebPlayer.ranks(ME, KEY)).hasMessage("sport.games.riotUnavailable");
    }

    @Test
    void asksRiotNothingForAsLongAsItSaysToWaitAfterTooManyQuestions() {
        String ranks = "/eun1/lol/league/v4/entries/by-puuid/" + PUUID;
        server.fail(ranks, 429);
        server.waitFor("120");
        assertThatThrownBy(() -> riotWebPlayer.ranks(ME, KEY)).hasMessage("sport.games.riotBusy");
        int asked = server.questions().size();

        server.answer(ranks, "[]");

        assertThatThrownBy(() -> riotWebPlayer.ranks(ME, KEY)).hasMessage("sport.games.riotBusy");
        assertThat(server.questions()).hasSize(asked);
    }

    private RiotWebPlayer playerOver(GameWebProperties properties) {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        return new RiotWebPlayer(
                properties,
                new GameWebClient(properties, jsonMapper),
                new StoredLolGames(properties, jsonMapper),
                new RiotPause(Clock.systemUTC()));
    }

    private String game(String id, int queue, String endedAt) {
        return "{\"metadata\":{\"matchId\":\"" + id + "\"},\"info\":{\"queueId\":" + queue
                + ",\"gameEndTimestamp\":" + endedAt + ",\"gameDuration\":1860,\"participants\":["
                + "{\"puuid\":\"" + PUUID + "\",\"riotIdGameName\":\"Sladamos\",\"riotIdTagline\":\"EUNE\","
                + "\"profileIcon\":4568,\"championId\":222,\"teamId\":100,\"win\":true,\"teamPosition\":\"BOTTOM\","
                + "\"kills\":12,\"deaths\":3,\"assists\":9,\"totalMinionsKilled\":220,\"neutralMinionsKilled\":11,"
                + "\"totalDamageDealtToChampions\":28500,\"visionScore\":21,\"item0\":3006,\"item1\":6672,"
                + "\"item2\":3031,\"item3\":0,\"item4\":0,\"item5\":0,\"item6\":3363,\"summoner1Id\":4,"
                + "\"summoner2Id\":7,\"largestMultiKill\":4,\"perks\":{\"styles\":[{\"selections\":"
                + "[{\"perk\":8008}]}]}},"
                + "{\"puuid\":\"puuid-other\",\"riotIdGameName\":\"Drakon\",\"riotIdTagline\":\"EUW\","
                + "\"championId\":412,\"teamId\":200,\"win\":false,\"kills\":2}]}}";
    }
}
