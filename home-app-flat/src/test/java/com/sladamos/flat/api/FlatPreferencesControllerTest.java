package com.sladamos.flat.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class FlatPreferencesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private FlatApiClient api;

    @BeforeEach
    void startEmpty() {
        new FlatTables(jdbcTemplate).clear();
        api = new FlatApiClient(mockMvc);
    }

    @Test
    void startsWithEveryRequirementWeighed() throws Exception {
        api.read("/requirements")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[0].criterion").value("COST"));
    }

    @Test
    void changesOneRequirement() throws Exception {
        api.putJson("/requirements/COST", "{\"weight\":4,\"required\":true,\"limit\":3400}")
                .andExpect(status().isNoContent());

        api.read("/requirements")
                .andExpect(jsonPath("$[0].weight").value(4))
                .andExpect(jsonPath("$[0].required").value(true))
                .andExpect(jsonPath("$[0].limit").value(3400));
    }

    @Test
    void refusesAnImpossibleRequirement() throws Exception {
        api.putJson("/requirements/COST", "{\"weight\":6,\"required\":true,\"limit\":3400}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("flat.validation.requirement"));
        api.putJson("/requirements/COST", "{\"weight\":5,\"required\":true}")
                .andExpect(status().isBadRequest());
        api.putJson("/requirements/PETS", "{\"weight\":5,\"required\":true,\"limit\":3}")
                .andExpect(status().isBadRequest());
        api.putJson("/requirements/POOL", "{\"weight\":5,\"required\":true}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void keepsThePlanOfBuying() throws Exception {
        String plan = "{\"price\":620000,\"contribution\":130000,\"saved\":45000,\"monthlySaving\":3500,"
                + "\"interest\":6.8,\"years\":25,\"extraCosts\":6.5,\"doneSteps\":[\"CREDIT_SCORE\"]}";

        api.putJson("/purchase", plan).andExpect(status().isNoContent());

        api.read("/purchase")
                .andExpect(jsonPath("$.price").value(620000))
                .andExpect(jsonPath("$.interest").value(6.8))
                .andExpect(jsonPath("$.extraCosts").value(6.5))
                .andExpect(jsonPath("$.doneSteps", contains("CREDIT_SCORE")));
        api.putJson("/purchase", plan.replace("\"years\":25", "\"years\":0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("flat.validation.purchase"));
    }
}
