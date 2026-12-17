package com.sladamos.organizer.api;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerSettingsControllerTest {

    private static final String DEFAULTS = "{\"reminderHour\":\"08:00\",\"desktopNotices\":true}";

    @Autowired
    private MockMvc mockMvc;

    private OrganizerApiClient api;

    @BeforeEach
    void startWithDefaults() {
        api = new OrganizerApiClient(mockMvc);
    }

    @AfterEach
    void bringBackDefaults() throws Exception {
        api.putJson("/settings", DEFAULTS);
    }

    @Test
    void remindsAtEightWithWindowsNotificationsAtFirst() throws Exception {
        api.read("/settings")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminderHour").value("08:00:00"))
                .andExpect(jsonPath("$.desktopNotices").value(true));
    }

    @Test
    void keepsTheChosenHourAndSwitch() throws Exception {
        api.putJson("/settings", "{\"reminderHour\":\"19:30\",\"desktopNotices\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reminderHour").value("19:30:00"))
                .andExpect(jsonPath("$.desktopNotices").value(false));

        api.read("/settings").andExpect(jsonPath("$.reminderHour").value("19:30:00"));
    }

    @Test
    void refusesSettingsWithoutAnHour() throws Exception {
        api.putJson("/settings", "{\"desktopNotices\":true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.reminderHour"));
    }
}
