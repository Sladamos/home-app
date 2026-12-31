package com.sladamos.trips.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.trips.TripsTestDatabase;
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
class TripControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TripsApiClient api;

    @BeforeEach
    void startEmpty() {
        new TripsTestDatabase(jdbcTemplate).empty();
        api = new TripsApiClient(mockMvc);
    }

    @Test
    void addsATripOnceAndKeepsItWhenTheSameAddingComesAgain() throws Exception {
        String id = UUID.randomUUID().toString();
        String wroclaw = "{\"place\":\"  Wrocław \",\"startsOn\":\"2099-02-13\",\"endsOn\":\"2099-02-15\","
                + "\"note\":\"Pociąg z Centralnej\"}";

        api.putJson("/trips/" + id, wroclaw)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.place").value("Wrocław"))
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.days", contains("2099-02-13", "2099-02-14", "2099-02-15")))
                .andExpect(jsonPath("$.settlement.totalGrosze").value(0));
        api.putJson("/trips/" + id, "{\"place\":\"Kraków\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.place").value("Wrocław"));
    }

    @Test
    void tellsPlannedTripsIdeasAndPastTripsApartInTheirOrder() throws Exception {
        api.addIdea("Toruń");
        api.addTrip("Kraków", "2020-10-17", "2020-10-18");
        api.addIdea("Gdańsk");
        api.addTrip("Zakopane", "2099-03-06", "2099-03-06");

        api.read("/trips")
                .andExpect(jsonPath("$[*].place", contains("Kraków", "Zakopane", "Gdańsk", "Toruń")))
                .andExpect(jsonPath("$[*].status", contains("PAST", "PLANNED", "IDEA", "IDEA")));
    }

    @Test
    void makesAOneDayTripWhenOnlyTheStartIsGiven() throws Exception {
        String id = UUID.randomUUID().toString();

        api.putJson("/trips/" + id, "{\"place\":\"Zakopane\",\"startsOn\":\"2099-03-06\"}")
                .andExpect(jsonPath("$.endsOn").value("2099-03-06"))
                .andExpect(jsonPath("$.days", hasSize(1)));
    }

    @Test
    void refusesTripsWithoutAPlaceOrWithTheEndBeforeTheStart() throws Exception {
        api.putJson("/trips/" + UUID.randomUUID(), "{\"place\":\"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.place"));
        api.putJson(
                        "/trips/" + UUID.randomUUID(),
                        "{\"place\":\"Wrocław\",\"startsOn\":\"2099-02-15\"," + "\"endsOn\":\"2099-02-13\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.dates"));
        api.putJson("/trips/" + UUID.randomUUID(), "{\"place\":\"Wrocław\",\"endsOn\":\"2099-02-13\"}")
                .andExpect(jsonPath("$.endsOn").value(nullValue()))
                .andExpect(jsonPath("$.status").value("IDEA"));
        api.putJson("/trips/" + UUID.randomUUID(), "{\"place\":\"" + "x".repeat(121) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.tooLong"));
        api.putJson(
                        "/trips/" + UUID.randomUUID(),
                        "{\"place\":\"Rok\",\"startsOn\":\"2099-01-01\"," + "\"endsOn\":\"2100-01-03\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.dates"));
        api.putJson("/trips/" + UUID.randomUUID(), "{\"place\":\"Wrocław\",\"startsOn\":\"jutro\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.request"));
    }

    @Test
    void changesTheSentPartsOfTheVersionItWasReadIn() throws Exception {
        String id = api.addTrip("Wrocław", "2099-02-13", "2099-02-15");

        api.patchJson("/trips/" + id, "{\"version\":1,\"note\":\"Walentynki\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.place").value("Wrocław"))
                .andExpect(jsonPath("$.note").value("Walentynki"))
                .andExpect(jsonPath("$.startsOn").value("2099-02-13"))
                .andExpect(jsonPath("$.version").value(2));
        api.patchJson("/trips/" + id, "{\"version\":2,\"dates\":{}}")
                .andExpect(jsonPath("$.status").value("IDEA"))
                .andExpect(jsonPath("$.days", hasSize(0)))
                .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void refusesAChangeOfAnOlderVersionSoNobodyLosesTheOtherPersonsChange() throws Exception {
        String id = api.addTrip("Wrocław", "2099-02-13", "2099-02-15");
        api.patchJson("/trips/" + id, "{\"version\":1,\"note\":\"Ola\"}").andExpect(status().isOk());

        api.patchJson("/trips/" + id, "{\"version\":1,\"note\":\"Adam\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messageKey").value("trips.conflict"));
        api.patchJson("/trips/" + id, "{\"note\":\"Adam\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.version"));
        api.read("/trips/" + id).andExpect(jsonPath("$.note").value("Ola"));
    }

    @Test
    void answersNotFoundForUnknownTrips() throws Exception {
        api.read("/trips/" + UUID.randomUUID())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("trips.notFound"));
        api.patchJson("/trips/" + UUID.randomUUID(), "{\"version\":1,\"note\":\"x\"}")
                .andExpect(status().isNotFound());
    }
}
