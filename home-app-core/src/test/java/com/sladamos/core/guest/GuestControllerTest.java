package com.sladamos.core.guest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.TestModules;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Import(TestModules.class)
class GuestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void tellsThatGuestsNeedTheCloudDatabase() throws Exception {
        mockMvc.perform(get("/api/core/guests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.guests").isEmpty());
    }

    @Test
    void refusesToInviteAGuestToALocalDatabase() throws Exception {
        mockMvc.perform(put("/api/core/guests/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ola\",\"modules\":[]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messageKey").value("guests.unavailable"));
    }

    @Test
    void refusesAGuestWithoutAName() throws Exception {
        mockMvc.perform(put("/api/core/guests/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \",\"modules\":[]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messageKey").value("guests.name"));
    }

    @Test
    void visitsNobodyAtFirst() throws Exception {
        mockMvc.perform(get("/api/core/host-connection"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("NONE"));
    }

    @Test
    void refusesABrokenCode() throws Exception {
        mockMvc.perform(put("/api/core/host-connection")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"nonsense\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messageKey").value("guests.code"));
    }
}
