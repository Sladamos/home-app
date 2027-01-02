package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.games.cs.CsLifetime;
import com.sladamos.sport.domain.games.cs.CsWeaponKills;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPerson;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import com.sladamos.sport.domain.games.cs.SteamRecord;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

class SteamWebPlayerTest {

    private static final String KEY = "STEAMKEY0123456789";
    private static final String ID = "76561197960287930";
    private static final String SUMMARY = "/steam/ISteamUser/GetPlayerSummaries/v2/?key=" + KEY + "&steamids=";
    private static final String STATS =
            "/steam/ISteamUserStats/GetUserStatsForGame/v2/?key=" + KEY + "&steamid=" + ID + "&appid=730";
    private static final String GAMES =
            "/steam/IPlayerService/GetOwnedGames/v1/?key=" + KEY + "&steamid=" + ID + "&include_played_free_games=1";

    @TempDir
    private Path directory;

    private FakeGameServer server;
    private SteamWebPlayer steamWebPlayer;

    @BeforeEach
    void start() throws IOException {
        server = new FakeGameServer();
        GameWebProperties properties = server.properties(directory);
        steamWebPlayer = new SteamWebPlayer(
                properties, new GameWebClient(properties, JsonMapper.builder().build()));
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void findsTheIdOfACustomProfileName() {
        server.answer(
                "/steam/ISteamUser/ResolveVanityURL/v1/?key=" + KEY + "&vanityurl=Sladamos",
                "{\"response\":{\"success\":1,\"steamid\":\"" + ID + "\"}}");

        assertThat(steamWebPlayer.resolve(new SteamProfileAddress("Sladamos"), KEY))
                .isEqualTo(new SteamId(ID));
        assertThat(steamWebPlayer.resolve(new SteamProfileAddress(ID), KEY)).isEqualTo(new SteamId(ID));
        assertThat(server.questions()).hasSize(1);
    }

    @Test
    void tellsWhenNoProfileHasTheName() {
        server.answer(
                "/steam/ISteamUser/ResolveVanityURL/v1/?key=" + KEY + "&vanityurl=nobody",
                "{\"response\":{\"success\":42,\"message\":\"No match\"}}");

        assertThatThrownBy(() -> steamWebPlayer.resolve(new SteamProfileAddress("nobody"), KEY))
                .hasMessage("sport.games.noSteamProfile");
    }

    @Test
    void readsTheProfileHoursAndLifetimeStatistics() {
        server.answer(
                SUMMARY + ID,
                "{\"response\":{\"players\":[{\"steamid\":\"" + ID
                        + "\",\"personaname\":\"Sladamos\",\"avatarfull\":\"https://avatars.example/full.jpg\"}]}}");
        server.answer(
                GAMES,
                "{\"response\":{\"games\":[{\"appid\":440,\"playtime_forever\":600},"
                        + "{\"appid\":730,\"playtime_forever\":111840,\"playtime_2weeks\":1410}]}}");
        server.answer(
                STATS,
                "{\"playerstats\":{\"stats\":["
                        + "{\"name\":\"total_kills\",\"value\":41230},{\"name\":\"total_deaths\",\"value\":38610},"
                        + "{\"name\":\"total_kills_headshot\",\"value\":19000},{\"name\":\"total_wins\",\"value\":2311},"
                        + "{\"name\":\"total_rounds_played\",\"value\":24980},{\"name\":\"total_mvps\",\"value\":3012},"
                        + "{\"name\":\"total_shots_fired\",\"value\":900000},{\"name\":\"total_shots_hit\",\"value\":170000},"
                        + "{\"name\":\"total_damage_done\",\"value\":3982400},{\"name\":\"total_planted_bombs\",\"value\":842},"
                        + "{\"name\":\"total_defused_bombs\",\"value\":311},{\"name\":\"total_kills_ak47\",\"value\":15000},"
                        + "{\"name\":\"total_kills_awp\",\"value\":4000},{\"name\":\"total_kills_deagle\",\"value\":0},"
                        + "{\"name\":\"total_kills_enemy_blinded\",\"value\":900}]}}");

        SteamRecord record = steamWebPlayer.read(new SteamId(ID), KEY);

        assertThat(record.person())
                .isEqualTo(new SteamPerson(new SteamId(ID), "Sladamos", "https://avatars.example/full.jpg"));
        assertThat(record.hours()).isEqualTo(1864.0);
        assertThat(record.hoursTwoWeeks()).isEqualTo(23.5);
        CsLifetime lifetime = record.lifetime().orElseThrow();
        assertThat(lifetime.kills()).isEqualTo(41230);
        assertThat(lifetime.deaths()).isEqualTo(38610);
        assertThat(lifetime.headshotKills()).isEqualTo(19000);
        assertThat(lifetime.damage()).isEqualTo(3982400);
        assertThat(lifetime.defusedBombs()).isEqualTo(311);
        assertThat(lifetime.weapons())
                .containsExactly(new CsWeaponKills("AK-47", 15000), new CsWeaponKills("AWP", 4000));
    }

    @Test
    void readsAProfileWithHiddenStatisticsAndGames() {
        server.answer(
                SUMMARY + ID,
                "{\"response\":{\"players\":[{\"steamid\":\"" + ID
                        + "\",\"personaname\":\"Sladamos\",\"avatarfull\":\"a.jpg\"}]}}");
        server.fail(STATS, 403);
        server.answer(GAMES, "{\"response\":{}}");

        SteamRecord record = steamWebPlayer.read(new SteamId(ID), KEY);

        assertThat(record.lifetime()).isEmpty();
        assertThat(record.hours()).isZero();
    }

    @Test
    void tellsAboutAWrongKeyAndAMissingProfile() {
        server.fail(SUMMARY + ID, 403);
        assertThatThrownBy(() -> steamWebPlayer.read(new SteamId(ID), KEY)).hasMessage("sport.games.steamKey");

        server.answer(SUMMARY + ID, "{\"response\":{\"players\":[]}}");
        assertThatThrownBy(() -> steamWebPlayer.read(new SteamId(ID), KEY)).hasMessage("sport.games.noSteamProfile");
    }

    @Test
    void readsManyPeopleInOneQuestion() {
        String other = "76561197960287931";
        server.answer(
                SUMMARY + ID + "," + other,
                "{\"response\":{\"players\":["
                        + "{\"steamid\":\"" + other + "\",\"personaname\":\"olka\",\"avatarfull\":\"o.jpg\"},"
                        + "{\"steamid\":\"" + ID + "\",\"personaname\":\"Sladamos\",\"avatarfull\":\"s.jpg\"}]}}");

        List<SteamPerson> people = steamWebPlayer.people(List.of(new SteamId(ID), new SteamId(other)), KEY);

        assertThat(people).extracting(SteamPerson::name).containsExactlyInAnyOrder("Sladamos", "olka");
        assertThat(steamWebPlayer.people(List.of(), KEY)).isEmpty();
        assertThat(server.questions()).hasSize(1);
    }

    @Test
    void tellsWhenSteamCannotBeReached() {
        server.stop();

        assertThatThrownBy(() -> steamWebPlayer.read(new SteamId(ID), KEY)).hasMessage("sport.games.steamUnavailable");
    }
}
