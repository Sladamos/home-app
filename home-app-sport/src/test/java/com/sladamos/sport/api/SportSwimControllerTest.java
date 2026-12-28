package com.sladamos.sport.api;

import static org.hamcrest.Matchers.contains;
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
class SportSwimControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM sport.swim");
        api = new SportApiClient(mockMvc);
    }

    @Test
    void addsASwimAndListsTheNewestFirst() throws Exception {
        api.addSwim("2026-12-01", 1000);
        String id = UUID.randomUUID().toString();

        api.putJson(
                        "/swims/" + id,
                        "{\"day\":\"2026-12-20\",\"place\":{\"name\":\" Jezioro \",\"poolLength\":null},"
                                + "\"effort\":{\"distance\":1500,\"durationSeconds\":1830},"
                                + "\"style\":\"BREASTSTROKE\",\"note\":\" zimno \"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.day").value("2026-12-20"))
                .andExpect(jsonPath("$.place.name").value("Jezioro"))
                .andExpect(jsonPath("$.place.poolLength").value(nullValue()))
                .andExpect(jsonPath("$.effort.distance").value(1500))
                .andExpect(jsonPath("$.effort.durationSeconds").value(1830))
                .andExpect(jsonPath("$.style").value("BREASTSTROKE"))
                .andExpect(jsonPath("$.note").value("zimno"));

        api.read("/swims").andExpect(jsonPath("$[*].day", contains("2026-12-20", "2026-12-01")));
    }

    @Test
    void replacesTheSameSwimSentAgain() throws Exception {
        String id = api.addSwim("2026-12-01", 1000);

        api.putJson("/swims/" + id, api.swim("2026-12-02", 1200))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effort.distance").value(1200));

        api.read("/swims").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void changesOnlyTheSentParts() throws Exception {
        String id = api.addSwim("2026-12-01", 1000);

        api.patchJson("/swims/" + id, "{\"effort\":{\"distance\":2000,\"durationSeconds\":2400}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.day").value("2026-12-01"))
                .andExpect(jsonPath("$.place.poolLength").value(25))
                .andExpect(jsonPath("$.effort.distance").value(2000))
                .andExpect(jsonPath("$.effort.durationSeconds").value(2400));
        api.patchJson("/swims/" + id, "{\"place\":{\"name\":\"Morze\"}}")
                .andExpect(jsonPath("$.place.name").value("Morze"))
                .andExpect(jsonPath("$.place.poolLength").value(nullValue()))
                .andExpect(jsonPath("$.style").value("FRONT_CRAWL"));
    }

    @Test
    void refusesWrongValuesAndKeepsTheLimits() throws Exception {
        String path = "/swims/" + UUID.randomUUID();

        api.putJson(path, api.swim("2026-12-01", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.swimDistance"));
        api.putJson(path, api.swim("2026-12-01", 30001)).andExpect(status().isBadRequest());
        api.putJson(path, api.swim("2026-12-01", 1000).replace("1950", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.swimDuration"));
        api.putJson(path, api.swim("2026-12-01", 1000).replace("25", "9"))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.poolLength"));
        api.putJson(path, api.swim("2026-12-01", 1000).replace("FRONT_CRAWL", "DOG"))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.request"));
        api.putJson(path, api.swim("2026-12-01", 1000).replace("\"day\":\"2026-12-01\",", ""))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.swimDay"));
        api.putJson(path, api.swim("2026-12-01", 1000).replace("Basen OSiR", "p".repeat(101)))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.swimPlace"));
        api.putJson(path, "{\"day\":\"2026-12-01\"}").andExpect(status().isBadRequest());

        api.read("/swims").andExpect(jsonPath("$", hasSize(0)));
        api.putJson(path, api.swim("2026-12-01", 30000).replace("Basen OSiR", "p".repeat(100)))
                .andExpect(status().isCreated());
    }

    @Test
    void tellsWhenTheSwimIsUnknown() throws Exception {
        api.patchJson("/swims/" + UUID.randomUUID(), "{\"note\":\"x\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("sport.entry.notFound"));
        api.putEmpty("/swim-trash/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    @Test
    void keepsADeletedSwimInTheTrashFor30Days() throws Exception {
        String id = api.addSwim("2026-12-01", 1000);

        api.putEmpty("/swim-trash/" + id).andExpect(status().isNoContent());
        api.putEmpty("/swim-trash/" + id).andExpect(status().isNoContent());

        api.read("/swims").andExpect(jsonPath("$", hasSize(0)));
        api.read("/swim-trash")
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].trashedOn").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$[0].purgedOn")
                        .value(LocalDate.now().plusDays(30).toString()));
        api.patchJson("/swims/" + id, "{\"note\":\"x\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.entry.inTrash"));

        api.remove("/swim-trash/" + id).andExpect(status().isNoContent());
        api.read("/swims").andExpect(jsonPath("$", hasSize(1)));
        api.read("/swim-trash").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void emptiesTheTrashForGood() throws Exception {
        String trashed = api.addSwim("2026-12-01", 1000);
        api.addSwim("2026-12-02", 1000);
        api.putEmpty("/swim-trash/" + trashed);

        api.remove("/swim-trash").andExpect(status().isNoContent());

        api.read("/swim-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/swims").andExpect(jsonPath("$", hasSize(1)));
        api.putJson("/swims/" + trashed, api.swim("2026-12-01", 1000)).andExpect(status().isCreated());
    }
}
