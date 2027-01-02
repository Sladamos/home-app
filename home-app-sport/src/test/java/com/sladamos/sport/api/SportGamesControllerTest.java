package com.sladamos.sport.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class SportGamesControllerTest {

    private static final String ID = "76561197960287930";
    private static final Path GAMES = Path.of("target", "test-games");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() throws IOException {
        jdbcTemplate.update("DELETE FROM sport.setting");
        if (Files.exists(GAMES)) {
            try (Stream<Path> paths = Files.walk(GAMES)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
        api = new SportApiClient(mockMvc);
    }

    @Test
    void tellsWhichKeysAreConfiguredWithoutShowingThemAndStartsWithoutAccounts() throws Exception {
        api.read("/games-settings")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys", contains("STEAM", "RIOT")))
                .andExpect(jsonPath("$.steamId").value(nullValue()))
                .andExpect(jsonPath("$.lolAccounts", empty()))
                .andExpect(content().string(not(containsString("STEAM0123456789"))))
                .andExpect(content().string(not(containsString("RGAPI-abc-12345"))));
    }

    @Test
    void takesNoKeysThroughTheApi() throws Exception {
        api.putJson("/game-keys/RIOT", "{\"value\":\"RGAPI-other-12345\"}").andExpect(status().is4xxClientError());
        api.remove("/game-keys/RIOT").andExpect(status().is4xxClientError());
    }

    @Test
    void connectsAndForgetsTheSteamProfile() throws Exception {
        api.putJson("/cs-account", "{\"profile\":\"https://steamcommunity.com/profiles/" + ID + "/\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steamId").value(ID));
        api.read("/games-settings").andExpect(jsonPath("$.steamId").value(ID));

        api.putJson("/cs-account", "{\"profile\":\"Sladamos\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("sport.games.steamUnavailable"));
        api.putJson("/cs-account", "{\"profile\":\"ala ma kota\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.steamProfile"));

        api.remove("/cs-account").andExpect(status().isNoContent());
        api.read("/games-settings").andExpect(jsonPath("$.steamId").value(nullValue()));
    }

    @Test
    void keepsLolAccountsInTheirOrder() throws Exception {
        api.putJson(
                        "/lol-accounts",
                        "{\"accounts\":[{\"riotId\":\"Sladamos#EUNE\",\"server\":\"EUNE\"},"
                                + "{\"riotId\":\"Chomik#2137\",\"server\":\"EUW\"}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lolAccounts[0].riotId").value("Sladamos#EUNE"))
                .andExpect(jsonPath("$.lolAccounts[1].server").value("EUW"));
        api.putJson("/lol-accounts", "{\"accounts\":[{\"riotId\":\"Chomik#2137\",\"server\":\"EUW\"}]}")
                .andExpect(jsonPath("$.lolAccounts", hasSize(1)));
        api.read("/games-settings")
                .andExpect(jsonPath("$.lolAccounts[0].riotId").value("Chomik#2137"));

        api.putJson("/lol-accounts", "{\"accounts\":[{\"riotId\":\"Chomik\",\"server\":\"EUW\"}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.riotId"));
        api.putJson("/lol-accounts", "{\"accounts\":[{\"riotId\":\"Chomik#2137\",\"server\":\"KR\"}]}")
                .andExpect(status().isBadRequest());
        api.putJson("/lol-accounts", "{\"accounts\":[{\"riotId\":\"Chomik#2137\"}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.lolServer"));
    }

    @Test
    void readsCsOnlyWithAProfileAndTellsWhenSteamIsUnreachable() throws Exception {
        api.read("/cs")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.games.noCsAccount"));
        api.putJson("/cs-account", "{\"profile\":\"" + ID + "\"}");
        api.read("/cs")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("sport.games.steamUnavailable"));
    }

    @Test
    void readsLolAndTellsWhenRiotIsUnreachable() throws Exception {
        api.read("/lol")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accounts", empty()))
                .andExpect(jsonPath("$.games", empty()));

        api.putJson("/lol-accounts", "{\"accounts\":[{\"riotId\":\"Sladamos#EUNE\",\"server\":\"EUNE\"}]}");
        api.read("/lol")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("sport.games.riotUnavailable"));
    }

    @Test
    void tellsWhenAGameOrAnAccountIsUnknown() throws Exception {
        api.read("/lol-games/nope?server=EUNE")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("sport.games.noLolGame"));
        mockMvc.perform(get("/api/sport/lol-live").param("riotId", "Nobody#EUNE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("sport.games.noRiotAccount"));
        api.read("/lol-live?riotId=Nobody")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.riotId"));
    }
}
