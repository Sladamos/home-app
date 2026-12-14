package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.Map;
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
class FinanceExpenseTemplateControllerTest {

    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private String put(String json) throws Exception {
        String id = UUID.randomUUID().toString();
        finance.putJson("/expense-templates/" + id, json).andExpect(status().isCreated());
        return id;
    }

    @Test
    void keepsTemplatesInTheOrderTheyWereAdded() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        put(finance.expenseTemplate("Obiad w pracy", food));
        put(finance.expenseTemplate("Kebab", food));

        finance.read("/expense-templates")
                .andExpect(jsonPath("$[*].title", contains("Obiad w pracy", "Kebab")))
                .andExpect(jsonPath("$[0].amount").value(2_800))
                .andExpect(jsonPath("$[0].shop").value("Stołówka"))
                .andExpect(jsonPath("$[0].accountId").value(FIRST))
                .andExpect(jsonPath("$[0].kindId").value(food))
                .andExpect(jsonPath("$[0].purpose").value("MUST"));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void changesATemplateSentAgain() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String json = finance.expenseTemplate("Kebab", food);
        String id = put(json);

        finance.putJson("/expense-templates/" + id, json.replace("2800", "3200"))
                .andExpect(status().isOk());

        finance.read("/expense-templates")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(3_200));
    }

    @Test
    void needsNoShop() throws Exception {
        String json = finance.expenseTemplate("Bilet", finance.kindNamed("Transport"));
        put(json.replace("\"shop\"", "\"missing\""));

        finance.read("/expense-templates").andExpect(jsonPath("$[0].shop").value(""));
    }

    @Test
    void removesATemplateOnce() throws Exception {
        String id = put(finance.expenseTemplate("Kebab", finance.kindNamed("Jedzenie")));

        finance.remove("/expense-templates/" + id).andExpect(status().isNoContent());
        finance.remove("/expense-templates/" + id).andExpect(status().isNoContent());

        finance.read("/expense-templates").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesWrongData() throws Exception {
        String path = "/expense-templates/" + UUID.randomUUID();
        String correct = finance.expenseTemplate("Kebab", finance.kindNamed("Jedzenie"));
        Map<String, String> wrongRequests = Map.of(
                correct.replace("Kebab", " "), "finance.validation.title",
                correct.replace("Kebab", "k".repeat(201)), "finance.validation.title",
                correct.replace("Stołówka", "s".repeat(101)), "finance.validation.text",
                correct.replace("2800", "0"), "finance.validation.amount",
                correct.replace("2800", "null"), "finance.validation.amount",
                correct.replace("\"purpose\"", "\"missing\""), "finance.validation.purpose",
                correct.replace("\"kindId\"", "\"missing\""), "finance.validation.kindId",
                correct.replace("\"accountId\"", "\"missing\""), "finance.validation.accountId");

        for (Map.Entry<String, String> wrong : wrongRequests.entrySet()) {
            finance.putJson(path, wrong.getKey())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.messageKey").value(wrong.getValue()));
        }
        finance.read("/expense-templates").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesAnUnknownKindOrAccount() throws Exception {
        String path = "/expense-templates/" + UUID.randomUUID();
        String unknown = UUID.randomUUID().toString();
        String correct = finance.expenseTemplate("Kebab", finance.kindNamed("Jedzenie"));

        finance.putJson(path, finance.expenseTemplate("Kebab", unknown))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownKind"));
        finance.putJson(path, correct.replace(FIRST, unknown))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownAccount"));
    }

    @Test
    void keepsItsKindAndAccountFromBeingRemovedButNotArchived() throws Exception {
        String trips = finance.kindNamed("Wycieczki");
        String savings = finance.addAccount("Skarbonka", "SAVINGS");
        String id = put(finance.expenseTemplate("Schronisko", trips).replace(FIRST, savings));

        finance.remove("/kinds/" + trips)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.kind.used"));
        finance.remove("/accounts/" + savings)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.used"));
        finance.patchJson("/kinds/" + trips, "{\"archived\":true}").andExpect(status().isOk());
        finance.patchJson("/accounts/" + savings, "{\"archived\":true}").andExpect(status().isOk());

        finance.remove("/expense-templates/" + id).andExpect(status().isNoContent());
        finance.remove("/kinds/" + trips).andExpect(status().isNoContent());
        finance.remove("/accounts/" + savings).andExpect(status().isNoContent());
    }
}
