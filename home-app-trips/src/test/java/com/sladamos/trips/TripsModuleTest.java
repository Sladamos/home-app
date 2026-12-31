package com.sladamos.trips;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class TripsModuleTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void showsTripsAmongTheModulesWithAMapInCoral() throws Exception {
        mockMvc.perform(get("/api/core/modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("trips"))
                .andExpect(jsonPath("$[0].path").value("/trips"))
                .andExpect(jsonPath("$[0].icon").value("map"))
                .andExpect(jsonPath("$[0].accent").value("coral"))
                .andExpect(jsonPath("$[0].names.pl").value("Wycieczki"))
                .andExpect(jsonPath("$[0].names.en").value("Trips"));
    }

    @Test
    void canBeSharedWithGuests() throws Exception {
        mockMvc.perform(get("/api/core/guests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].id").value("trips"))
                .andExpect(jsonPath("$.modules[0].names.pl").value("Wycieczki"));
    }

    @Test
    void seatsTheOwnerAtHisOwnTrips() throws Exception {
        mockMvc.perform(get("/api/trips/seat"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.side").value("OWN"))
                .andExpect(jsonPath("$.me").value("owner"));
        mockMvc.perform(get("/api/trips/people"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("owner"))
                .andExpect(jsonPath("$[0].owner").value(true))
                .andExpect(jsonPath("$[0].me").value(true))
                .andExpect(jsonPath("$[0].active").value(true));
    }
}
