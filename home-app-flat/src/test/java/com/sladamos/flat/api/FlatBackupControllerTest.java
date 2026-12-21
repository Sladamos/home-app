package com.sladamos.flat.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.ModuleBackup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class FlatBackupControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ModuleBackup moduleBackup;

    private FlatApiClient api;

    @BeforeEach
    void startEmpty() {
        new FlatTables(jdbcTemplate).clear();
        api = new FlatApiClient(mockMvc);
    }

    private ResultActions inspect(byte[] file) throws Exception {
        return mockMvc.perform(post("/api/flat/backup/summary")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(file));
    }

    @Test
    void bringsEverythingBackFromOneFile() throws Exception {
        String older = api.addFlat("Kwiatowa 12");
        String photo = api.addPhoto(older);
        api.putJson("/flats/" + older + "/rating", "{\"stars\":4}");
        api.putJson("/flats/" + older + "/checks/DAMP", "{\"answer\":\"BAD\"}");
        api.putJson("/flats/" + older + "/plan", api.layout(0));
        api.addFlat("Ogrodowa 31");
        byte[] file = api.read("/backup")
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        new FlatTables(jdbcTemplate).clear();
        api.addFlat("Dodane później");

        inspect(file)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flats").value(2))
                .andExpect(jsonPath("$.photos").value(1));
        api.putFile("/backup", file).andExpect(status().isNoContent());

        api.read("/flats")
                .andExpect(jsonPath("$[*].name", contains("Ogrodowa 31", "Kwiatowa 12")))
                .andExpect(jsonPath("$[1].facts.size").value(48.5))
                .andExpect(jsonPath("$[1].visitAt").value("2026-12-28T11:00:00"))
                .andExpect(jsonPath("$[1].ratings.mine").value(4))
                .andExpect(jsonPath("$[1].checks.DAMP").value("BAD"))
                .andExpect(jsonPath("$[1].planned").value(true));
        api.read("/photos/" + photo).andExpect(content().bytes(api.jpeg()));
        api.read("/requirements").andExpect(jsonPath("$", hasSize(11)));
    }

    @Test
    void changesNothingWhenTheFileIsNotABackup() throws Exception {
        api.addFlat("Kwiatowa 12");
        byte[] file = "{\"flats\":[]}".getBytes();

        inspect(file)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.backup.format"));
        api.putFile("/backup", file).andExpect(status().isUnprocessableContent());

        api.read("/flats").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void joinsTheBackupOfTheWholeHomeApp() {
        assertThat(moduleBackup.moduleId()).isEqualTo("flat");
        assertThat(moduleBackup.create().name()).matches("flat-\\d{8}-\\d{6}\\.zip");
    }
}
