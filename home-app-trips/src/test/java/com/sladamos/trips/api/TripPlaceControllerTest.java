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
class TripPlaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TripsApiClient api;

    private String wroclaw;

    @BeforeEach
    void startWithOneTrip() throws Exception {
        new TripsTestDatabase(jdbcTemplate).empty();
        api = new TripsApiClient(mockMvc);
        wroclaw = api.addTrip("Wrocław", "2099-02-13", "2099-02-15");
    }

    @Test
    void addsAPlaceOnceToADayOfTheTrip() throws Exception {
        String id = UUID.randomUUID().toString();
        String hydropolis = "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Hydropolis\",\"day\":\"2099-02-14\","
                + "\"time\":\"10:30\",\"link\":\"https://hydropolis.pl\",\"sortKey\":1}";

        api.putJson("/places/" + id, hydropolis)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.places[0].id").value(id))
                .andExpect(jsonPath("$.places[0].day").value("2099-02-14"))
                .andExpect(jsonPath("$.places[0].time").value("10:30:00"))
                .andExpect(jsonPath("$.places[0].version").value(1))
                .andExpect(jsonPath("$.places[0].marks", hasSize(0)));
        api.putJson("/places/" + id, hydropolis).andExpect(status().isOk()).andExpect(jsonPath("$.places", hasSize(1)));
        api.read("/trips").andExpect(jsonPath("$[0].places").value(1));
    }

    @Test
    void refusesDaysOutsideTheTripAndBrokenLinks() throws Exception {
        api.putJson(
                        "/places/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Rynek\"," + "\"day\":\"2099-02-16\",\"sortKey\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.day"));
        api.putJson(
                        "/places/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Rynek\","
                                + "\"link\":\"javascript:alert(1)\",\"sortKey\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.link"));
        api.putJson("/places/" + UUID.randomUUID(), "{\"tripId\":\"" + wroclaw + "\",\"name\":\"\",\"sortKey\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.name"));
        api.putJson(
                        "/places/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + UUID.randomUUID() + "\",\"name\":\"Rynek\"," + "\"sortKey\":1}")
                .andExpect(status().isNotFound());
        api.putJson("/places/" + UUID.randomUUID(), "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Rynek\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.position"));
    }

    @Test
    void ordersEveryDayByTimeFirstAndThenByTheDraggedPositionWithPlacesWithoutADayLast() throws Exception {
        api.addPlace(wroclaw, "\"name\":\"Bez dnia\",\"sortKey\":0");
        api.addPlace(wroclaw, "\"name\":\"Kolacja\",\"day\":\"2099-02-13\",\"time\":\"19:00\",\"sortKey\":9");
        api.addPlace(wroclaw, "\"name\":\"Krasnale\",\"day\":\"2099-02-13\",\"sortKey\":2");
        api.addPlace(wroclaw, "\"name\":\"Rynek\",\"day\":\"2099-02-13\",\"sortKey\":1");
        api.addPlace(wroclaw, "\"name\":\"Śniadanie\",\"day\":\"2099-02-13\",\"time\":\"09:00\",\"sortKey\":5");
        api.addPlace(wroclaw, "\"name\":\"Zoo\",\"day\":\"2099-02-14\",\"sortKey\":1");

        api.read("/trips/" + wroclaw)
                .andExpect(jsonPath(
                        "$.places[*].name", contains("Śniadanie", "Kolacja", "Rynek", "Krasnale", "Zoo", "Bez dnia")));
    }

    @Test
    void movesAPlaceToAnotherDayOrToNoDayByDragging() throws Exception {
        String rynek = api.addPlace(wroclaw, "\"name\":\"Rynek\",\"day\":\"2099-02-13\",\"sortKey\":1");
        api.addPlace(wroclaw, "\"name\":\"Zoo\",\"day\":\"2099-02-14\",\"sortKey\":1");
        api.addPlace(wroclaw, "\"name\":\"Ostrów\",\"day\":\"2099-02-14\",\"sortKey\":2");

        api.putJson("/places/" + rynek + "/spot", "{\"version\":1,\"day\":\"2099-02-14\",\"sortKey\":1.5}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places[*].name", contains("Zoo", "Rynek", "Ostrów")))
                .andExpect(jsonPath("$.places[1].day").value("2099-02-14"))
                .andExpect(jsonPath("$.places[1].version").value(2));
        api.putJson("/places/" + rynek + "/spot", "{\"version\":2,\"sortKey\":0}")
                .andExpect(jsonPath("$.places[2].name").value("Rynek"))
                .andExpect(jsonPath("$.places[2].day").value(nullValue()));
        api.putJson("/places/" + rynek + "/spot", "{\"version\":2,\"day\":\"2099-02-13\",\"sortKey\":0}")
                .andExpect(status().isConflict());
        api.putJson("/places/" + rynek + "/spot", "{\"version\":3,\"day\":\"2099-03-01\",\"sortKey\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.day"));
    }

    @Test
    void changesTheSentPartsAndClearsTheTimeWithAnEmptyOne() throws Exception {
        String id = api.addPlace(
                wroclaw,
                "\"name\":\"Hydropolis\",\"day\":\"2099-02-14\",\"time\":\"10:30\",\"note\":\"Bilety\",\"sortKey\":1");

        api.patchJson("/places/" + id, "{\"version\":1,\"time\":\"\",\"name\":\"Hydropolis i rzeka\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places[0].name").value("Hydropolis i rzeka"))
                .andExpect(jsonPath("$.places[0].time").value(nullValue()))
                .andExpect(jsonPath("$.places[0].note").value("Bilety"))
                .andExpect(jsonPath("$.places[0].day").value("2099-02-14"));
        api.patchJson("/places/" + id, "{\"version\":2,\"time\":\"25:00\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("trips.validation.time"));
        api.patchJson("/places/" + id, "{\"version\":1,\"note\":\"x\"}").andExpect(status().isConflict());
    }

    @Test
    void marksWhatThePersonAtThisHomeAppWantsAndWhereTheyHaveBeen() throws Exception {
        String id = api.addPlace(wroclaw, "\"name\":\"Hydropolis\",\"sortKey\":1");

        api.patchJson("/places/" + id + "/marks", "{\"wants\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places[0].marks[0].personId").value("owner"))
                .andExpect(jsonPath("$.places[0].marks[0].wants").value(true))
                .andExpect(jsonPath("$.places[0].marks[0].been").value(false))
                .andExpect(jsonPath("$.places[0].version").value(1));
        api.patchJson("/places/" + id + "/marks", "{\"been\":true}")
                .andExpect(jsonPath("$.places[0].marks[0].wants").value(true))
                .andExpect(jsonPath("$.places[0].marks[0].been").value(true));
        api.patchJson("/places/" + id + "/marks", "{\"wants\":false,\"been\":false}")
                .andExpect(jsonPath("$.places[0].marks", hasSize(0)));
    }

    @Test
    void putsPlacesOfDaysThatAreNoLongerInTheTripAmongThePlacesWithoutADay() throws Exception {
        api.addPlace(wroclaw, "\"name\":\"Zoo\",\"day\":\"2099-02-15\",\"sortKey\":1");

        api.patchJson(
                        "/trips/" + wroclaw,
                        "{\"version\":1,\"dates\":{\"startsOn\":\"2099-02-13\"," + "\"endsOn\":\"2099-02-14\"}}")
                .andExpect(jsonPath("$.places[0].day").value(nullValue()));
        api.patchJson(
                        "/trips/" + wroclaw,
                        "{\"version\":2,\"dates\":{\"startsOn\":\"2099-02-13\"," + "\"endsOn\":\"2099-02-15\"}}")
                .andExpect(jsonPath("$.places[0].day").value("2099-02-15"));
    }
}
