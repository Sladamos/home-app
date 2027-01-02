package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.cs.CsMatch;
import com.sladamos.sport.domain.games.cs.CsMatchPlayer;
import com.sladamos.sport.domain.games.cs.CsMultikills;
import com.sladamos.sport.domain.games.cs.CsOutcome;
import com.sladamos.sport.domain.games.cs.CsSkills;
import com.sladamos.sport.domain.games.cs.CsSource;
import com.sladamos.sport.domain.games.cs.LeetifyRecord;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class LeetifyWebPlayerTest {

    private static final String KEY = "leetify-key-123";
    private static final String ME = "76561197960287930";
    private static final String MATE = "76561197960287931";
    private static final String PROFILE = "/leetify/v3/profile?steam64_id=" + ME;
    private static final String MATCHES = "/leetify/v3/profile/matches?steam64_id=" + ME;
    private static final String PROFILE_ANSWER = "{\"name\":\"Sladamos\",\"steam64_id\":\"" + ME + "\","
            + "\"ranks\":{\"premier\":14862,\"faceit\":6,\"faceit_elo\":1321,\"leetify\":1.2},"
            + "\"rating\":{\"aim\":61.5,\"positioning\":48.2,\"utility\":39.9,\"clutch\":0.12,\"opening\":-0.03},"
            + "\"recent_matches\":["
            + "{\"id\":\"premier-1\",\"data_source\":\"matchmaking\",\"outcome\":\"win\",\"rank\":14862,"
            + "\"rank_type\":11,\"map_name\":\"de_mirage\",\"score\":[13,9]},"
            + "{\"id\":\"faceit-1\",\"data_source\":\"faceit\",\"outcome\":\"loss\",\"rank\":1321,"
            + "\"map_name\":\"de_nuke\",\"score\":[10,13]},"
            + "{\"id\":\"comp-1\",\"data_source\":\"matchmaking_competitive\",\"outcome\":\"tie\",\"rank\":14,"
            + "\"map_name\":\"de_inferno\",\"score\":[12,12]},"
            + "{\"id\":\"wingman-1\",\"data_source\":\"matchmaking_wingman\",\"outcome\":\"win\",\"rank\":8,"
            + "\"map_name\":\"de_vertigo\",\"score\":[9,5]}]}";

    @TempDir
    private Path directory;

    private FakeGameServer server;
    private LeetifyWebPlayer leetifyWebPlayer;

    @BeforeEach
    void start() throws IOException {
        server = new FakeGameServer();
        GameWebProperties properties = server.properties(directory);
        leetifyWebPlayer = new LeetifyWebPlayer(
                properties, new GameWebClient(properties, JsonMapper.builder().build()));
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void readsRanksSkillsAndEveryPlayerOfTheMatches() {
        server.answer(PROFILE, PROFILE_ANSWER);
        server.answer(
                MATCHES,
                "[" + match("premier-1", "de_mirage", "2027-01-01T20:00:00Z", "13,9") + ","
                        + match("faceit-1", "de_nuke", "2027-01-01T18:00:00Z", "10,13") + ","
                        + match("comp-1", "de_inferno", "2026-12-31T18:00:00Z", "12,12") + ","
                        + match("wingman-1", "de_vertigo", "2026-12-30T18:00:00Z", "9,5") + "]");

        LeetifyRecord record = leetifyWebPlayer.analysis(new SteamId(ME), KEY).orElseThrow();

        assertThat(record.premier()).contains(14862);
        assertThat(record.faceitLevel()).contains(6);
        assertThat(record.faceitElo()).contains(1321);
        assertThat(record.skills()).contains(new CsSkills(61.5, 48.2, 39.9, 0.12, -0.03));
        assertThat(record.matches())
                .extracting(CsMatch::id)
                .containsExactly("wingman-1", "comp-1", "faceit-1", "premier-1");
        assertThat(record.matches())
                .extracting(CsMatch::source)
                .containsExactly(CsSource.WINGMAN, CsSource.COMPETITIVE, CsSource.FACEIT, CsSource.PREMIER);
        CsMatch premier = record.matches().getLast();
        assertThat(premier.map()).isEqualTo("Mirage");
        assertThat(premier.finishedAt()).isEqualTo(Instant.parse("2027-01-01T20:00:00Z"));
        assertThat(premier.rank()).contains(14862);
        CsMatchPlayer me = premier.playerOf(new SteamId(ME)).orElseThrow();
        assertThat(me.kills()).isEqualTo(23);
        assertThat(me.deaths()).isEqualTo(13);
        assertThat(me.assists()).isEqualTo(5);
        assertThat(me.damagePerRound()).isEqualTo(85.4);
        assertThat(me.headshotShare()).isEqualTo(39);
        assertThat(me.multikills()).isEqualTo(new CsMultikills(2, 1, 0));
        assertThat(premier.outcomeOf(me.team())).isEqualTo(CsOutcome.WIN);
        assertThat(premier.scoreOf(me.team())).isEqualTo(13);
        assertThat(premier.players()).hasSize(2);
        assertThat(server.keys()).containsOnly(KEY);
    }

    @Test
    void readsNothingForAPlayerLeetifyDoesNotKnow() {
        server.fail(PROFILE, 404);

        assertThat(leetifyWebPlayer.analysis(new SteamId(ME), KEY)).isEmpty();
    }

    @Test
    void tellsAboutAWrongKeyAndAnUnreachableLeetify() {
        server.fail(PROFILE, 401);
        assertThatThrownBy(() -> leetifyWebPlayer.analysis(new SteamId(ME), KEY))
                .hasMessage("sport.games.leetifyKey");

        server.fail(PROFILE, 500);
        assertThatThrownBy(() -> leetifyWebPlayer.analysis(new SteamId(ME), KEY))
                .hasMessage("sport.games.leetifyUnavailable");
    }

    @Test
    void keepsAMatchWithoutRankWhenTheProfileDoesNotListIt() {
        server.answer(PROFILE, "{\"ranks\":{},\"recent_matches\":[]}");
        server.answer(MATCHES, "[" + match("old-1", "de_anubis", "2026-11-01T18:00:00Z", "13,3") + "]");

        LeetifyRecord record = leetifyWebPlayer.analysis(new SteamId(ME), KEY).orElseThrow();

        assertThat(record.premier()).isEmpty();
        assertThat(record.skills()).isEmpty();
        assertThat(record.matches()).singleElement().satisfies(match -> {
            assertThat(match.rank()).isEmpty();
            assertThat(match.source()).isEqualTo(CsSource.OTHER);
            assertThat(match.map()).isEqualTo("Anubis");
        });
    }

    private String match(String id, String map, String finishedAt, String scores) {
        String[] score = scores.split(",");
        return "{\"id\":\"" + id + "\",\"finished_at\":\"" + finishedAt + "\",\"data_source\":\"x\",\"map_name\":\""
                + map + "\",\"team_scores\":[{\"team_number\":2,\"score\":" + score[0]
                + "},{\"team_number\":3,\"score\":" + score[1] + "}],\"stats\":["
                + "{\"steam64_id\":\"" + ME + "\",\"name\":\"Sladamos\",\"initial_team_number\":2,\"total_kills\":23,"
                + "\"total_deaths\":13,\"total_assists\":5,\"dpr\":85.4,\"total_hs_kills\":9,\"multi3k\":2,"
                + "\"multi4k\":1,\"multi5k\":0,\"mvps\":4},"
                + "{\"steam64_id\":\"" + MATE + "\",\"name\":\"olka\",\"initial_team_number\":3,\"total_kills\":15,"
                + "\"total_deaths\":18,\"total_assists\":3,\"dpr\":70.1,\"total_hs_kills\":6}]}";
    }
}
