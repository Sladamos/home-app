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

    private static final String DEFAULTS = "{\"reminderHour\":\"08:00\",\"desktopNotices\":true,"
            + "\"quietHours\":{\"on\":true,\"from\":\"22:00\",\"to\":\"08:00\"}}";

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
        api.putJson(
                        "/settings",
                        DEFAULTS.replace("\"08:00\",\"desktopNotices\":true", "\"19:30\",\"desktopNotices\":false"))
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

    @Test
    void keepsRepeatsQuietAtNightAtFirst() throws Exception {
        api.read("/settings")
                .andExpect(jsonPath("$.quietHours.on").value(true))
                .andExpect(jsonPath("$.quietHours.from").value("22:00:00"))
                .andExpect(jsonPath("$.quietHours.to").value("08:00:00"));
    }

    @Test
    void keepsTheHoursOfSwitchedOffQuietHours() throws Exception {
        String settings = "{\"reminderHour\":\"08:00\",\"desktopNotices\":true,"
                + "\"quietHours\":{\"on\":false,\"from\":\"23:30\",\"to\":\"06:15\"}}";

        api.putJson("/settings", settings).andExpect(status().isOk());

        api.read("/settings")
                .andExpect(jsonPath("$.quietHours.on").value(false))
                .andExpect(jsonPath("$.quietHours.from").value("23:30:00"))
                .andExpect(jsonPath("$.quietHours.to").value("06:15:00"));
    }

    @Test
    void refusesQuietHoursWithoutAnEnd() throws Exception {
        String settings = "{\"reminderHour\":\"08:00\",\"desktopNotices\":true,"
                + "\"quietHours\":{\"on\":true,\"from\":\"23:30\"}}";

        api.putJson("/settings", settings)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.quietHours"));
    }

    @Test
    void refusesSettingsWithoutQuietHours() throws Exception {
        api.putJson("/settings", "{\"reminderHour\":\"09:00\",\"desktopNotices\":true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.quietHours"));
    }
}
