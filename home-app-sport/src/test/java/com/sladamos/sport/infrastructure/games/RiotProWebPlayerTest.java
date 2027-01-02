package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProPlayerRef;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolRunePage;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class RiotProWebPlayerTest {

    private static final String KEY = "RGAPI-test-key-123";
    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");
    private static final String LEAGUES = "/kr/lol/league/v4/";

    @TempDir
    private Path directory;

    private FakeGameServer server;
    private RiotProWebPlayer riotProWebPlayer;

    @BeforeEach
    void start() throws IOException {
        server = new FakeGameServer();
        GameWebProperties properties = server.properties(directory);
        String base = properties.riotRegionAddress().toString().replace("/europe", "");
        LolProProperties proProperties = new LolProProperties(
                Map.of(LolProServer.EUW, URI.create(base + "/euw1"), LolProServer.KR, URI.create(base + "/kr")),
                Map.of(LolProServer.EUW, URI.create(base + "/europe"), LolProServer.KR, URI.create(base + "/asia")));
        riotProWebPlayer = new RiotProWebPlayer(
                proProperties,
                new RiotWebAsker(
                        new GameWebClient(properties, JsonMapper.builder().build()), new RiotPause(Clock.systemUTC())),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void readsTheHighLadderFromChallengerToMasterBestFirst() {
        server.answer(
                LEAGUES + "challengerleagues/by-queue/RANKED_SOLO_5x5",
                "{\"entries\":[{\"puuid\":\"c-2\",\"leaguePoints\":1200},{\"puuid\":\"c-1\",\"leaguePoints\":1800}]}");
        server.answer(
                LEAGUES + "grandmasterleagues/by-queue/RANKED_SOLO_5x5",
                "{\"entries\":[{\"puuid\":\"g-1\",\"leaguePoints\":700},{\"puuid\":\"c-1\",\"leaguePoints\":1}]}");
        server.answer(LEAGUES + "masterleagues/by-queue/RANKED_SOLO_5x5", "{\"entries\":[{\"leaguePoints\":5}]}");

        LolLadder ladder = riotProWebPlayer.ladder(LolProServer.KR, KEY);

        assertThat(ladder).isEqualTo(new LolLadder(LolProServer.KR, List.of("c-1", "c-2", "g-1"), NOW));
        assertThat(server.keys()).containsOnly(KEY);
    }

    @Test
    void readsOnlyTheSoloGamesOfTheLastTwoWeeksAndDropsStrangeIds() {
        long from = NOW.minusSeconds(14 * 24 * 3600).getEpochSecond();
        server.answer(
                "/europe/lol/match/v5/matches/by-puuid/p-1/ids?queue=420&type=ranked&start=0&count=20&startTime="
                        + from,
                "[\"EUW1_7001\",\"../admin\",\"EUW1_7002\"]");

        assertThat(riotProWebPlayer.soloGames(new LolProPlayerRef(LolProServer.EUW, "p-1"), KEY))
                .containsExactly("EUW1_7001", "EUW1_7002");
    }

    @Test
    void readsTheGameWithTheOrderOfItemsTheStartAndTheSkills() {
        server.answer("/asia/lol/match/v5/matches/KR_5", match(420));
        server.answer("/asia/lol/match/v5/matches/KR_5/timeline", timeline());

        LolProGame game = riotProWebPlayer
                .game(new LolPendingGame(LolProServer.KR, "KR_5"), KEY)
                .orElseThrow();

        assertThat(game.id()).isEqualTo("KR_5");
        assertThat(game.patch()).isEqualTo("16.24");
        assertThat(game.server()).isEqualTo(LolProServer.KR);
        assertThat(game.playedAt()).isEqualTo(Instant.ofEpochMilli(1798000000000L));
        LolProPlayer jinx = game.players().getFirst();
        assertThat(jinx.championId()).isEqualTo(222);
        assertThat(jinx.position()).isEqualTo("BOTTOM");
        assertThat(jinx.team()).isEqualTo(100);
        assertThat(jinx.win()).isTrue();
        assertThat(jinx.items()).containsExactly(6672, 3006, 3031);
        assertThat(jinx.startItems()).containsExactly(1055, 2003);
        assertThat(jinx.spells()).containsExactly(4, 7);
        assertThat(jinx.runes())
                .isEqualTo(new LolRunePage(
                        8000, List.of(8008, 9111, 9104, 8014), 8100, List.of(8139, 8135), List.of(5005, 5008, 5011)));
        assertThat(jinx.skills()).isEqualTo("1312");
        assertThat(game.players().getLast().items()).containsExactly(3157);
    }

    @Test
    void skipsGamesOutsideSoloQueueAndMissingGames() {
        server.answer("/europe/lol/match/v5/matches/EUW1_9", match(440));
        server.fail("/europe/lol/match/v5/matches/EUW1_404", 404);

        assertThat(riotProWebPlayer.game(new LolPendingGame(LolProServer.EUW, "EUW1_9"), KEY))
                .isEmpty();
        assertThat(riotProWebPlayer.game(new LolPendingGame(LolProServer.EUW, "EUW1_404"), KEY))
                .isEmpty();
        assertThat(riotProWebPlayer.game(new LolPendingGame(LolProServer.EUW, "../x"), KEY))
                .isEmpty();
    }

    @Test
    void waitsWhenRiotAsksToSlowDown() {
        server.fail(LEAGUES + "challengerleagues/by-queue/RANKED_SOLO_5x5", 429);
        server.waitFor("60");

        assertThatThrownBy(() -> riotProWebPlayer.ladder(LolProServer.KR, KEY)).hasMessage("sport.games.riotBusy");
        assertThatThrownBy(() -> riotProWebPlayer.ladder(LolProServer.KR, KEY)).hasMessage("sport.games.riotBusy");
        assertThat(server.questions()).hasSize(1);
    }

    private String match(int queue) {
        return "{\"info\":{\"queueId\":" + queue
                + ",\"gameVersion\":\"16.24.846.9498\",\"gameEndTimestamp\":1798000000000,"
                + "\"participants\":["
                + "{\"participantId\":1,\"championId\":222,\"teamPosition\":\"BOTTOM\",\"teamId\":100,\"win\":true,"
                + "\"item0\":3006,\"item1\":6672,\"item2\":3031,\"item3\":0,\"item4\":0,\"item5\":0,\"item6\":3340,"
                + "\"summoner1Id\":4,\"summoner2Id\":7,"
                + "\"perks\":{\"statPerks\":{\"defense\":5011,\"flex\":5008,\"offense\":5005},\"styles\":["
                + "{\"style\":8000,\"selections\":[{\"perk\":8008},{\"perk\":9111},{\"perk\":9104},{\"perk\":8014}]},"
                + "{\"style\":8100,\"selections\":[{\"perk\":8139},{\"perk\":8135}]}]}},"
                + "{\"participantId\":2,\"championId\":103,\"teamPosition\":\"MIDDLE\",\"teamId\":200,\"win\":false,"
                + "\"item0\":3157,\"summoner1Id\":4,\"summoner2Id\":14,\"perks\":{}}]}}";
    }

    private String timeline() {
        return "{\"info\":{\"frames\":[{\"events\":["
                + "{\"type\":\"ITEM_PURCHASED\",\"participantId\":1,\"itemId\":1055,\"timestamp\":5000},"
                + "{\"type\":\"ITEM_PURCHASED\",\"participantId\":1,\"itemId\":1036,\"timestamp\":6000},"
                + "{\"type\":\"ITEM_UNDO\",\"participantId\":1,\"beforeId\":1036,\"afterId\":0,\"timestamp\":7000},"
                + "{\"type\":\"ITEM_PURCHASED\",\"participantId\":1,\"itemId\":2003,\"timestamp\":8000},"
                + "{\"type\":\"SKILL_LEVEL_UP\",\"participantId\":1,\"skillSlot\":1,\"levelUpType\":\"NORMAL\"},"
                + "{\"type\":\"SKILL_LEVEL_UP\",\"participantId\":1,\"skillSlot\":3,\"levelUpType\":\"NORMAL\"},"
                + "{\"type\":\"SKILL_LEVEL_UP\",\"participantId\":1,\"skillSlot\":2,\"levelUpType\":\"EVOLVE\"},"
                + "{\"type\":\"WARD_PLACED\",\"participantId\":0}]},{\"events\":["
                + "{\"type\":\"ITEM_PURCHASED\",\"participantId\":1,\"itemId\":6672,\"timestamp\":600000},"
                + "{\"type\":\"SKILL_LEVEL_UP\",\"participantId\":1,\"skillSlot\":1,\"levelUpType\":\"NORMAL\"},"
                + "{\"type\":\"SKILL_LEVEL_UP\",\"participantId\":1,\"skillSlot\":2,\"levelUpType\":\"NORMAL\"},"
                + "{\"type\":\"ITEM_PURCHASED\",\"participantId\":1,\"itemId\":3006,\"timestamp\":700000},"
                + "{\"type\":\"ITEM_PURCHASED\",\"participantId\":1,\"itemId\":3031,\"timestamp\":900000}]}]}}";
    }
}
