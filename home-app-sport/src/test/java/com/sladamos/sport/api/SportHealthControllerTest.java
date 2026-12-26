package com.sladamos.sport.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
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
class SportHealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM sport.weight");
        jdbcTemplate.update("DELETE FROM sport.blood_pressure");
        api = new SportApiClient(mockMvc);
    }

    @Test
    void keepsOneWeightADayNewestFirst() throws Exception {
        api.addWeight("2026-12-01", 85400);
        String id = UUID.randomUUID().toString();

        api.putJson("/weights/" + id, api.weight("2026-12-20", 84900))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.day").value("2026-12-20"))
                .andExpect(jsonPath("$.grams").value(84900));
        api.putJson("/weights/" + UUID.randomUUID(), api.weight("2026-12-20", 84000))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.weight.dayTaken"));
        api.putJson("/weights/" + id, api.weight("2026-12-20", 84000)).andExpect(status().isOk());

        api.read("/weights").andExpect(jsonPath("$[*].grams", contains(84000, 85400)));
    }

    @Test
    void movesAWeightToAFreeDayOnly() throws Exception {
        String id = api.addWeight("2026-12-01", 85400);
        api.addWeight("2026-12-02", 85000);

        api.patchJson("/weights/" + id, "{\"day\":\"2026-12-02\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.weight.dayTaken"));
        api.patchJson("/weights/" + id, "{\"day\":\"2026-12-03\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grams").value(85400));
        api.patchJson("/weights/" + id, "{\"grams\":85100}")
                .andExpect(jsonPath("$.day").value("2026-12-03"))
                .andExpect(jsonPath("$.grams").value(85100));
    }

    @Test
    void freesTheDayOfATrashedWeightAndRefusesToBringItBackOnATakenDay() throws Exception {
        String trashed = api.addWeight("2026-12-01", 85400);
        api.putEmpty("/weight-trash/" + trashed).andExpect(status().isNoContent());

        api.addWeight("2026-12-01", 85000);

        api.remove("/weight-trash/" + trashed)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.weight.dayTaken"));
        api.read("/weight-trash").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusesAWeightOutsideTheLimits() throws Exception {
        String path = "/weights/" + UUID.randomUUID();

        api.putJson(path, api.weight("2026-12-01", 19999))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.weight"));
        api.putJson(path, api.weight("2026-12-01", 400001)).andExpect(status().isBadRequest());
        api.putJson(path, "{\"grams\":85000}")
                .andExpect(jsonPath("$.messageKey").value("sport.validation.weightDay"));

        api.putJson(path, api.weight("2026-12-01", 20000)).andExpect(status().isCreated());
        api.putJson("/weights/" + UUID.randomUUID(), api.weight("2026-12-02", 400000))
                .andExpect(status().isCreated());
    }

    @Test
    void keepsManyBloodPressuresADayNewestFirst() throws Exception {
        api.addBloodPressure("2026-12-20T07:30:00", 128, 82);
        String id = UUID.randomUUID().toString();

        api.putJson("/blood-pressures/" + id, api.bloodPressure("2026-12-20T21:05:00", 135, 88))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.measuredAt").value("2026-12-20T21:05:00"))
                .andExpect(jsonPath("$.reading.systolic").value(135))
                .andExpect(jsonPath("$.reading.diastolic").value(88))
                .andExpect(jsonPath("$.reading.pulse").value(64));
        api.putJson(
                        "/blood-pressures/" + UUID.randomUUID(),
                        "{\"measuredAt\":\"2026-12-19T08:00:00\",\"reading\":{\"systolic\":120,\"diastolic\":80}}")
                .andExpect(jsonPath("$.reading.pulse").value(nullValue()));

        api.read("/blood-pressures").andExpect(jsonPath("$[*].reading.systolic", contains(135, 128, 120)));
    }

    @Test
    void changesTheReadingOrTheTimeOfABloodPressure() throws Exception {
        String id = api.addBloodPressure("2026-12-20T07:30:00", 128, 82);

        api.patchJson("/blood-pressures/" + id, "{\"reading\":{\"systolic\":118,\"diastolic\":76}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.measuredAt").value("2026-12-20T07:30:00"))
                .andExpect(jsonPath("$.reading.systolic").value(118))
                .andExpect(jsonPath("$.reading.pulse").value(nullValue()));
        api.patchJson("/blood-pressures/" + id, "{\"measuredAt\":\"2026-12-20T07:45:00\"}")
                .andExpect(jsonPath("$.measuredAt").value("2026-12-20T07:45:00"))
                .andExpect(jsonPath("$.reading.systolic").value(118));
    }

    @Test
    void refusesABloodPressureThatCannotBe() throws Exception {
        String path = "/blood-pressures/" + UUID.randomUUID();

        api.putJson(path, api.bloodPressure("2026-12-20T07:30:00", 80, 80))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.diastolic"));
        api.putJson(path, api.bloodPressure("2026-12-20T07:30:00", 49, 30))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.systolic"));
        api.putJson(path, api.bloodPressure("2026-12-20T07:30:00", 301, 80))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.systolic"));
        api.putJson(path, api.bloodPressure("2026-12-20T07:30:00", 120, 29))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.diastolic"));
        api.putJson(path, api.bloodPressure("2026-12-20T07:30:00", 120, 80).replace("64", "24"))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.pulse"));
        api.putJson(path, "{\"reading\":{\"systolic\":120,\"diastolic\":80}}")
                .andExpect(jsonPath("$.messageKey").value("sport.validation.bloodPressureTime"));
        api.putJson(path, "{\"measuredAt\":\"2026-12-20T07:30:00\"}")
                .andExpect(jsonPath("$.messageKey").value("sport.validation.systolic"));

        api.read("/blood-pressures").andExpect(jsonPath("$", hasSize(0)));
        api.putJson(path, api.bloodPressure("2026-12-20T07:30:00", 300, 200)).andExpect(status().isCreated());
    }

    @Test
    void keepsDeletedBloodPressuresInTheirTrash() throws Exception {
        String id = api.addBloodPressure("2026-12-20T07:30:00", 128, 82);

        api.putEmpty("/blood-pressure-trash/" + id).andExpect(status().isNoContent());

        api.read("/blood-pressures").andExpect(jsonPath("$", hasSize(0)));
        api.read("/blood-pressure-trash")
                .andExpect(jsonPath("$[0].reading.systolic").value(128));
        api.remove("/blood-pressure-trash").andExpect(status().isNoContent());
        api.read("/blood-pressure-trash").andExpect(jsonPath("$", hasSize(0)));
    }
}
