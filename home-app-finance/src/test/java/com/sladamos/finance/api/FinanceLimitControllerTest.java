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
class FinanceLimitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private void assertNothingIsLimited() throws Exception {
        finance.read("/limits")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.want").isEmpty())
                .andExpect(jsonPath("$.kinds", hasSize(0)));
    }

    @Test
    void limitsNothingAtFirst() throws Exception {
        assertNothingIsLimited();
    }

    @Test
    void limitsOnlyTheSentKinds() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String json = finance.limits(null, food, 150_000);

        finance.putJson("/limits", json).andExpect(status().isNoContent());
        finance.putJson("/limits", json).andExpect(status().isNoContent());

        finance.read("/limits")
                .andExpect(jsonPath("$.want").isEmpty())
                .andExpect(jsonPath("$.kinds[*].kindId", contains(food)))
                .andExpect(jsonPath("$.kinds[*].amount", contains(150_000)));
    }

    @Test
    void replacesAllLimitsAndClearsThem() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String trips = finance.kindNamed("Wycieczki");
        finance.putJson("/limits", finance.limits(100_000L, food, 150_000)).andExpect(status().isNoContent());
        finance.putJson("/limits", finance.limits(90_000L, trips, 30_000)).andExpect(status().isNoContent());

        finance.read("/limits")
                .andExpect(jsonPath("$.want").value(90_000))
                .andExpect(jsonPath("$.kinds[*].kindId", contains(trips)));

        finance.putJson("/limits", "{}").andExpect(status().isNoContent());
        assertNothingIsLimited();
    }

    @Test
    void refusesWrongAmountsAndRepeatedKinds() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String limit = "{\"kindId\":\"" + food + "\",\"amount\":100}";

        finance.putJson("/limits", finance.limits(null, food, 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson("/limits", "{\"want\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson("/limits", "{\"kinds\":[{\"kindId\":\"" + food + "\"}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson("/limits", "{\"kinds\":[" + limit + "," + limit + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.repeatedLimit"));
        assertNothingIsLimited();
    }

    @Test
    void refusesAnUnknownKind() throws Exception {
        String unknown = UUID.randomUUID().toString();

        finance.putJson("/limits", finance.limits(null, unknown, 100))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownKind"));
    }

    @Test
    void forgetsTheLimitOfARemovedKindAndKeepsTheOthers() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        finance.putJson("/limits", finance.limits(100_000L, food, 150_000)).andExpect(status().isNoContent());

        finance.remove("/kinds/" + food).andExpect(status().isNoContent());

        finance.read("/limits").andExpect(jsonPath("$.want").value(100_000)).andExpect(jsonPath("$.kinds", hasSize(0)));
    }
}
