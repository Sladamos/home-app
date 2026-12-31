package com.sladamos.trips.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.trips.TripsTestDatabase;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class TripsTrashAndBackupControllerTest {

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
    void putsAPlaceInTheTrashAndBringsItBack() throws Exception {
        String zoo = api.addPlace(wroclaw, "\"name\":\"Zoo\",\"sortKey\":1");
        api.addPlace(wroclaw, "\"name\":\"Rynek\",\"sortKey\":2");

        api.putEmpty("/trash/PLACE/" + zoo).andExpect(status().isNoContent());
        api.putEmpty("/trash/PLACE/" + zoo).andExpect(status().isNoContent());

        api.read("/trips/" + wroclaw).andExpect(jsonPath("$.places[*].name", contains("Rynek")));
        api.read("/trips").andExpect(jsonPath("$[0].places").value(1));
        api.read("/trash")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].kind").value("PLACE"))
                .andExpect(jsonPath("$[0].name").value("Zoo"))
                .andExpect(jsonPath("$[0].tripPlace").value("Wrocław"))
                .andExpect(jsonPath("$[0].trashedOn").isNotEmpty());
        api.patchJson("/places/" + zoo, "{\"version\":2,\"note\":\"x\"}").andExpect(status().isNotFound());

        api.remove("/trash/PLACE/" + zoo).andExpect(status().isNoContent());
        api.read("/trips/" + wroclaw).andExpect(jsonPath("$.places[*].name", contains("Zoo", "Rynek")));
        api.remove("/trash/PLACE/" + zoo).andExpect(status().isNotFound());
    }

    @Test
    void takesThePartsOfATripAlongIntoTheTrash() throws Exception {
        api.addPlace(wroclaw, "\"name\":\"Zoo\",\"sortKey\":1");
        String pociag = api.addCost(wroclaw, "\"name\":\"Pociąg\",\"amount\":21000,\"currency\":\"PLN\"");
        api.putEmpty("/trash/COST/" + pociag).andExpect(status().isNoContent());

        api.putEmpty("/trash/TRIP/" + wroclaw).andExpect(status().isNoContent());

        api.read("/trips").andExpect(jsonPath("$", hasSize(0)));
        api.read("/trips/" + wroclaw).andExpect(status().isNotFound());
        api.read("/trash")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].kind").value("TRIP"))
                .andExpect(jsonPath("$[0].name").value("Wrocław"));
        api.putJson(
                        "/places/" + UUID.randomUUID(),
                        "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Ostrów\"," + "\"sortKey\":1}")
                .andExpect(status().isNotFound());

        api.remove("/trash/TRIP/" + wroclaw).andExpect(status().isNoContent());
        api.read("/trips/" + wroclaw)
                .andExpect(jsonPath("$.places", hasSize(1)))
                .andExpect(jsonPath("$.costs", hasSize(0)));
        api.read("/trash").andExpect(jsonPath("$[*].name", contains("Pociąg")));
    }

    @Test
    void emptiesTheTrashForGood() throws Exception {
        String zoo = api.addPlace(wroclaw, "\"name\":\"Zoo\",\"sortKey\":1");
        String krakow = api.addIdea("Kraków");
        api.putEmpty("/trash/PLACE/" + zoo);
        api.putEmpty("/trash/TRIP/" + krakow);

        api.remove("/trash").andExpect(status().isNoContent());

        api.read("/trash").andExpect(jsonPath("$", hasSize(0)));
        api.remove("/trash/TRIP/" + krakow).andExpect(status().isNotFound());
        api.read("/trips").andExpect(jsonPath("$[*].place", contains("Wrocław")));
    }

    @Test
    void bringsBackEverythingFromABackup() throws Exception {
        String zoo =
                api.addPlace(wroclaw, "\"name\":\"Zoo\",\"day\":\"2099-02-14\",\"time\":\"10:00\",\"sortKey\":1.5");
        api.patchJson("/places/" + zoo + "/marks", "{\"wants\":true}");
        api.addCost(
                wroclaw, "\"name\":\"Lot\",\"amount\":8900,\"currency\":\"EUR\",\"rate\":4.27,\"paidBy\":\"owner\"");
        api.putJson(
                "/stays/" + UUID.randomUUID(),
                "{\"tripId\":\"" + wroclaw + "\",\"name\":\"Hotel\"," + "\"checkIn\":\"14:00\",\"priceGrosze\":39000}");
        api.read("/people");
        byte[] backup = api.read("/backup")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", Matchers.containsString("trips-")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        api.putEmpty("/trash/TRIP/" + wroclaw);
        api.addIdea("Toruń");

        api.inspect(backup)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trips").value(1));
        api.restore(backup).andExpect(status().isNoContent());

        api.read("/trips").andExpect(jsonPath("$[*].place", contains("Wrocław")));
        api.read("/trips/" + wroclaw)
                .andExpect(jsonPath("$.places[0].time").value(Matchers.startsWith("10:00")))
                .andExpect(jsonPath("$.places[0].sortKey").value(1.5))
                .andExpect(jsonPath("$.places[0].marks[0].wants").value(true))
                .andExpect(jsonPath("$.costs[0].grosze").value(38003))
                .andExpect(jsonPath("$.stays[0].priceGrosze").value(39000))
                .andExpect(jsonPath("$.settlement.paid[0].grosze").value(38003));
    }

    @Test
    void refusesFilesThatAreNoBackupOfTrips() throws Exception {
        byte[] text = "nie kopia".getBytes(StandardCharsets.UTF_8);

        api.inspect(text)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("trips.backup.format"));
        api.restore(text).andExpect(status().isUnprocessableContent());
        api.read("/trips").andExpect(jsonPath("$", hasSize(1)));
    }
}
