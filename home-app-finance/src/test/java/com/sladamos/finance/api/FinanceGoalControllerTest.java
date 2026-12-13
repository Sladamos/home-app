package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceGoalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private static final String ENTRY = "{\"amount\":20000,\"date\":\"2026-12-09\"}";

    private String addGoal(String name) throws Exception {
        String id = UUID.randomUUID().toString();
        finance.putJson("/goals/" + id, finance.goal(name, 2_000_000)).andExpect(status().isCreated());
        return id;
    }

    @Test
    void collectsMoneyWrittenByHand() throws Exception {
        String goal = addGoal("Auto");
        addGoal("Wakacje");
        String entry = "/goals/" + goal + "/entries/" + UUID.randomUUID();
        finance.putJson(entry, ENTRY).andExpect(status().isCreated());
        finance.putJson(entry, ENTRY).andExpect(status().isOk());
        finance.putJson("/goals/" + goal + "/entries/" + UUID.randomUUID(), ENTRY)
                .andExpect(status().isCreated());

        finance.read("/goals")
                .andExpect(jsonPath("$[*].name", contains("Auto", "Wakacje")))
                .andExpect(jsonPath("$[0].target").value(2_000_000))
                .andExpect(jsonPath("$[0].startDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].deadline").value("2027-12-01"))
                .andExpect(jsonPath("$[0].entries[*].amount", contains(20_000, 20_000)));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void changesAGoalWithoutLosingItsEntries() throws Exception {
        String goal = addGoal("Auto");
        finance.putJson("/goals/" + goal + "/entries/" + UUID.randomUUID(), ENTRY);

        finance.putJson("/goals/" + goal, "{\"name\":\"Rower\",\"target\":300000,\"startDate\":\"2026-12-01\"}")
                .andExpect(status().isOk());

        finance.read("/goals")
                .andExpect(jsonPath("$[0].name").value("Rower"))
                .andExpect(jsonPath("$[0].deadline").isEmpty())
                .andExpect(jsonPath("$[0].entries", hasSize(1)));
    }

    @Test
    void removesEntriesAndGoalsRepeatedly() throws Exception {
        String goal = addGoal("Auto");
        String entry = "/goals/" + goal + "/entries/" + UUID.randomUUID();
        finance.putJson(entry, ENTRY);

        finance.remove(entry).andExpect(status().isNoContent());
        finance.remove(entry).andExpect(status().isNoContent());
        finance.read("/goals").andExpect(jsonPath("$[0].entries", hasSize(0)));
        finance.putJson(entry, ENTRY);
        finance.remove("/goals/" + goal).andExpect(status().isNoContent());
        finance.remove("/goals/" + goal).andExpect(status().isNoContent());
        finance.remove(entry).andExpect(status().isNoContent());
        finance.read("/goals").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesWrongData() throws Exception {
        String path = "/goals/" + UUID.randomUUID();
        String correct = finance.goal("Auto", 100);

        finance.putJson(path, finance.goal(" ", 100))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.name"));
        finance.putJson(path, finance.goal("Auto", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson(path, correct.replace("2027-12-01", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.deadline"));
        finance.putJson(path + "/entries/" + UUID.randomUUID(), ENTRY)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("finance.goal.notFound"));
        finance.read("/goals").andExpect(jsonPath("$", hasSize(0)));
    }
}
