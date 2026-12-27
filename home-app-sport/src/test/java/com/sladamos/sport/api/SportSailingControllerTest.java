package com.sladamos.sport.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.time.LocalDate;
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
class SportSailingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM sport.logbook_entry");
        jdbcTemplate.update("DELETE FROM sport.cruise_waypoint");
        jdbcTemplate.update("DELETE FROM sport.cruise");
        api = new SportApiClient(mockMvc);
    }

    @Test
    void addsACruiseOnceAndListsCruisesNewestFirst() throws Exception {
        String id = UUID.randomUUID().toString();
        api.addCruise("Chorwacja", "2026-09-12");

        api.putJson("/cruises/" + id, api.cruise("Bałtyk", "2026-07-04"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Bałtyk"))
                .andExpect(jsonPath("$.from").value("2026-07-04"))
                .andExpect(jsonPath("$.to").value("2026-07-10"))
                .andExpect(jsonPath("$.role").value("WATCH_OFFICER"))
                .andExpect(jsonPath("$.hours").value(62))
                .andExpect(jsonPath("$.nightHours").value(14))
                .andExpect(jsonPath("$.waypoints[1].name").value("Hel"))
                .andExpect(jsonPath("$.logbook", hasSize(0)));
        api.putJson("/cruises/" + id, api.cruise("Bałtyk drugi raz", "2026-07-04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Bałtyk drugi raz"));

        api.read("/cruises")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Chorwacja"))
                .andExpect(jsonPath("$[1].name").value("Bałtyk drugi raz"));
    }

    @Test
    void refusesACruiseThatCannotBe() throws Exception {
        String path = "/cruises/" + UUID.randomUUID();

        api.putJson(path, api.cruise("", "2026-07-04"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.cruiseName"));
        api.putJson(path, api.cruise("Bałtyk", "2026-07-04").replace("\"to\":\"2026-07-10\"", "\"to\":\"2026-07-01\""))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.cruisePeriod"));
        api.putJson(path, api.cruise("Bałtyk", "2026-07-04").replace("\"nightHours\":14", "\"nightHours\":70"))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.cruiseNightHours"));
        api.putJson(path, api.cruise("Bałtyk", "2026-07-04").replace("WATCH_OFFICER", "ADMIRAL"))
                .andExpect(status().isBadRequest());
        api.putJson(path, api.cruise("Bałtyk", "2026-07-04").replace("54.60", "95"))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.waypoint"));
        api.read("/cruises").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void changesOnlyTheSentPartsOfACruise() throws Exception {
        String id = api.addCruise("Bałtyk", "2026-07-04");

        api.patchJson("/cruises/" + id, "{\"waypoints\":[{\"latitude\":54.52,\"longitude\":18.55,\"name\":\"\"}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waypoints", hasSize(1)))
                .andExpect(jsonPath("$.waypoints[0].name").value(""))
                .andExpect(jsonPath("$.name").value("Bałtyk"));
        api.patchJson("/cruises/" + id, "{\"sailing\":{\"hours\":null,\"nightHours\":null}}")
                .andExpect(jsonPath("$.hours").value(nullValue()))
                .andExpect(jsonPath("$.nightHours").value(nullValue()))
                .andExpect(jsonPath("$.yacht").value("Zawisza Czarny"));
        api.patchJson("/cruises/" + id, "{\"board\":{\"yacht\":\"Zawisza Czarny\",\"role\":\"SKIPPER\"}}")
                .andExpect(jsonPath("$.role").value("SKIPPER"))
                .andExpect(jsonPath("$.skipper").value(""));
        api.patchJson("/cruises/" + id, "{\"to\":\"2026-07-01\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.cruisePeriod"));
        api.patchJson("/cruises/" + UUID.randomUUID(), "{\"name\":\"Nic\"}").andExpect(status().isNotFound());
    }

    @Test
    void writesTheLogbookInTimeOrder() throws Exception {
        String id = api.addCruise("Bałtyk", "2026-07-04");
        String entry = UUID.randomUUID().toString();
        String path = "/cruises/" + id + "/logbook/" + entry;

        api.putJson(path, api.logbookEntry("2026-07-04T12:30:00", "Hel")).andExpect(status().isCreated());
        api.putJson(
                        "/cruises/" + id + "/logbook/" + UUID.randomUUID(),
                        api.logbookEntry("2026-07-04T08:00:00", "Wyjście"))
                .andExpect(status().isCreated());
        api.putJson(path, api.logbookEntry("2026-07-04T12:30:00", "Hel, zacumowani"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logbook", hasSize(2)))
                .andExpect(jsonPath("$.logbook[0].text").value("Wyjście"))
                .andExpect(jsonPath("$.logbook[1].text").value("Hel, zacumowani"))
                .andExpect(jsonPath("$.logbook[1].windForce").value(4))
                .andExpect(jsonPath("$.logbook[1].windDirection").value("W"))
                .andExpect(jsonPath("$.logbook[1].course").value(95));

        api.putJson(path, api.logbookEntry("2026-07-04T12:30:00", "Hel").replace("\"course\":95", "\"course\":null"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logbook[1].course").value(nullValue()));
        api.putJson(path, api.logbookEntry("2026-07-04T12:30:00", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.logbookText"));
        api.putJson(path, api.logbookEntry("2026-07-04T12:30:00", "Hel").replace("\"windForce\":4", "\"windForce\":10"))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.wind"));

        api.remove(path).andExpect(status().isOk()).andExpect(jsonPath("$.logbook", hasSize(1)));
        api.remove(path).andExpect(status().isNotFound());
        api.putJson(
                        "/cruises/" + UUID.randomUUID() + "/logbook/" + entry,
                        api.logbookEntry("2026-07-04T12:30:00", "Hel"))
                .andExpect(status().isNotFound());
    }

    @Test
    void doesNotLetOneLogbookEntryBelongToTwoCruises() throws Exception {
        String first = api.addCruise("Bałtyk", "2026-07-04");
        String second = api.addCruise("Chorwacja", "2026-09-12");
        String entry = UUID.randomUUID().toString();

        api.putJson("/cruises/" + first + "/logbook/" + entry, api.logbookEntry("2026-07-04T08:00:00", "Wyjście"));

        api.putJson("/cruises/" + second + "/logbook/" + entry, api.logbookEntry("2026-09-12T08:00:00", "Split"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.logbook.elsewhere"));
    }

    @Test
    void keepsDeletedCruisesWithTheirLogbookInTheTrashFor30Days() throws Exception {
        String id = api.addCruise("Bałtyk", "2026-07-04");
        api.putJson(
                "/cruises/" + id + "/logbook/" + UUID.randomUUID(), api.logbookEntry("2026-07-04T08:00:00", "Wyjście"));

        api.putEmpty("/cruise-trash/" + id).andExpect(status().isNoContent());

        api.read("/cruises").andExpect(jsonPath("$", hasSize(0)));
        api.read("/cruise-trash")
                .andExpect(jsonPath("$[0].name").value("Bałtyk"))
                .andExpect(jsonPath("$[0].from").value("2026-07-04"))
                .andExpect(jsonPath("$[0].trashedOn").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$[0].purgedOn")
                        .value(LocalDate.now().plusDays(30).toString()));
        api.patchJson("/cruises/" + id, "{\"name\":\"Nic\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.entry.inTrash"));

        api.remove("/cruise-trash/" + id).andExpect(status().isNoContent());
        api.read("/cruises").andExpect(jsonPath("$[0].logbook", hasSize(1)));
        api.putEmpty("/cruise-trash/" + id);
        api.remove("/cruise-trash").andExpect(status().isNoContent());
        api.read("/cruise-trash").andExpect(jsonPath("$", hasSize(0)));
        api.putEmpty("/cruise-trash/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    @Test
    void givesTheSeaMarksAndTheWindAddressFromTheSettings() throws Exception {
        api.read("/map-settings")
                .andExpect(jsonPath("$.seaMarks.address").value(containsString("{z}")))
                .andExpect(jsonPath("$.seaMarks.attribution").exists())
                .andExpect(jsonPath("$.windAddress").value(containsString("{latitude}")));
    }
}
