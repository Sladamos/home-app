package com.sladamos.organizer.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerPhoneTaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.phone_task");
        jdbcTemplate.update("DELETE FROM organizer.task");
        api = new OrganizerApiClient(mockMvc);
    }

    private String sendFromPhone(String text) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO organizer.phone_task (id, written_text, written_at) VALUES (?, ?, ?)",
                id,
                text,
                LocalDateTime.of(2026, 12, 18, 9, 30));
        return id.toString();
    }

    @Test
    void showsWaitingSentencesInTheOrderTheyCame() throws Exception {
        String first = sendFromPhone("jutro 18 odebrać paczkę");
        jdbcTemplate.update("UPDATE organizer.phone_task SET description = 'Kod 1234'");
        sendFromPhone("kupić żarówki");

        api.read("/phone-tasks")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text", contains("jutro 18 odebrać paczkę", "kupić żarówki")))
                .andExpect(jsonPath("$[*].description", contains("Kod 1234", "")))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[0].writtenAt").value("2026-12-18T09:30:00"));
        api.read("/tasks").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void stopsWaitingOnceItIsSavedAsATask() throws Exception {
        String approved = sendFromPhone("odebrać paczkę");
        sendFromPhone("kupić żarówki");

        api.putJson("/tasks/" + approved, api.oneOff("Odebrać paczkę", "2026-12-19"))
                .andExpect(status().isCreated());

        api.read("/phone-tasks").andExpect(jsonPath("$[*].text", contains("kupić żarówki")));
        api.read("/tasks").andExpect(jsonPath("$[*].id", contains(approved)));
    }

    @Test
    void keepsWaitingWhenTheTaskIsRefused() throws Exception {
        String id = sendFromPhone("odebrać paczkę");

        api.putJson("/tasks/" + id, api.oneOff(" ", null)).andExpect(status().is4xxClientError());

        api.read("/phone-tasks").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void removesASkippedSentenceOnce() throws Exception {
        String skipped = sendFromPhone("odebrać paczkę");
        sendFromPhone("kupić żarówki");

        api.remove("/phone-tasks/" + skipped).andExpect(status().isNoContent());
        api.remove("/phone-tasks/" + skipped).andExpect(status().isNoContent());

        api.read("/phone-tasks").andExpect(jsonPath("$[*].text", contains("kupić żarówki")));
    }

    @Test
    void keepsWaitingSentencesWhenABackupIsRestored() throws Exception {
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        sendFromPhone("odebrać paczkę");

        api.restore(backup).andExpect(status().is2xxSuccessful());

        api.read("/phone-tasks").andExpect(jsonPath("$", hasSize(1)));
    }
}
