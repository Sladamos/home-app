package com.sladamos.sport.api;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class SportChessControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM sport.setting");
        api = new SportApiClient(mockMvc);
    }

    @Test
    void keepsOneChessComLoginAndForgetsIt() throws Exception {
        api.read("/chess-account")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(nullValue()));

        api.putJson("/chess-account", "{\"login\":\" Ola_K \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("Ola_K"));
        api.putJson("/chess-account", "{\"login\":\"Hikaru\"}")
                .andExpect(jsonPath("$.login").value("Hikaru"));
        api.read("/chess-account").andExpect(jsonPath("$.login").value("Hikaru"));

        api.remove("/chess-account").andExpect(status().isNoContent());
        api.read("/chess-account").andExpect(jsonPath("$.login").value(nullValue()));
    }

    @Test
    void refusesALoginChessComCannotHave() throws Exception {
        api.putJson("/chess-account", "{\"login\":\"a b\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.chessLogin"));
        api.putJson("/chess-account", "{}").andExpect(jsonPath("$.messageKey").value("sport.validation.chessLogin"));
    }

    @Test
    void readsGamesOnlyWithALoginAndTellsWhenChessComIsUnreachable() throws Exception {
        api.read("/chess")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.chess.noLogin"));

        api.putJson("/chess-account", "{\"login\":\"Ola\"}");

        api.read("/chess")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("sport.chess.unavailable"));
    }
}
