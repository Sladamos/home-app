package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceRecurringIncomeControllerTest {

    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private final LocalDate today = LocalDate.now();

    private String put(String json) throws Exception {
        String id = UUID.randomUUID().toString();
        finance.putJson("/recurring-incomes/" + id, json).andExpect(status().isCreated());
        return id;
    }

    private ResultActions book(String id, LocalDate date, long amount) throws Exception {
        String json = "{\"date\":\"" + date + "\",\"amount\":" + amount + "}";
        return finance.putJson("/recurring-incomes/" + id + "/booked-months/" + YearMonth.from(date), json);
    }

    @Test
    void waitsForACheckAndBooksTheIncomeThatCame() throws Exception {
        String id = put(finance.recurringIncome("Wypłata", today));
        finance.read("/recurring-incomes")
                .andExpect(jsonPath("$[*].title", contains("Wypłata")))
                .andExpect(jsonPath("$[0].amount").value(1_000_000))
                .andExpect(jsonPath("$[0].accountId").value(FIRST))
                .andExpect(jsonPath("$[0].source").value("SALARY"))
                .andExpect(jsonPath("$[0].dayOfMonth").value(today.getDayOfMonth()))
                .andExpect(jsonPath("$[0].nextDate").value(today.toString()));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));

        book(id, today, 1_020_000).andExpect(status().isCreated());
        book(id, today, 1_020_000).andExpect(status().isOk());

        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Wypłata"))
                .andExpect(jsonPath("$[0].date").value(today.toString()))
                .andExpect(jsonPath("$[0].flow.type").value("INCOME"))
                .andExpect(jsonPath("$[0].flow.amount").value(1_020_000))
                .andExpect(jsonPath("$[0].flow.toAccountId").value(FIRST))
                .andExpect(jsonPath("$[0].flow.source").value("SALARY"));
        finance.read("/recurring-incomes")
                .andExpect(jsonPath("$[0].nextDate").value(today.plusMonths(1).toString()));
    }

    @Test
    void skipsAMonthAndRefusesOneThatDoesNotWait() throws Exception {
        String id = put(finance.recurringIncome("Odsetki", today));
        String path = "/recurring-incomes/" + id + "/skipped-months/";

        finance.putJson(path + YearMonth.from(today.plusMonths(1)), "{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.notDue"));
        finance.putJson(path + YearMonth.from(today), "{}").andExpect(status().isCreated());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/recurring-incomes")
                .andExpect(jsonPath("$[0].nextDate").value(today.plusMonths(1).toString()));
    }

    @Test
    void keepsBookedIncomesAfterItIsRemoved() throws Exception {
        String id = put(finance.recurringIncome("Wypłata", today));
        book(id, today, 1_000_000).andExpect(status().isCreated());

        finance.remove("/recurring-incomes/" + id).andExpect(status().isNoContent());
        finance.remove("/recurring-incomes/" + id).andExpect(status().isNoContent());

        finance.read("/recurring-incomes").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusesWrongData() throws Exception {
        String path = "/recurring-incomes/" + UUID.randomUUID();
        String correct = finance.recurringIncome("Wypłata", today);

        finance.putJson(path, finance.recurringIncome(" ", today))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.title"));
        finance.putJson(path, correct.replace("\"amount\"", "\"missing\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson(path, correct.replace("\"dayOfMonth\"", "\"missing\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.dayOfMonth"));
        finance.putJson(path, finance.recurringIncome("Wypłata", today.minusMonths(13)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.tooEarly"));
        finance.putJson(path, correct.replace(FIRST, UUID.randomUUID().toString()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownAccount"));
        finance.read("/recurring-incomes").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void takesOtherAsTheSourceWhenNoneIsGiven() throws Exception {
        put(finance.recurringIncome("Najem", today).replace("\"source\":\"SALARY\",", ""));

        finance.read("/recurring-incomes").andExpect(jsonPath("$[0].source").value("OTHER"));
    }

    @Test
    void keepsItsAccount() throws Exception {
        String id = put(finance.recurringIncome("Wypłata", today.plusDays(1)));
        String archive = "{\"archived\":true}";

        finance.remove("/accounts/" + FIRST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.used"));
        finance.patchJson("/accounts/" + FIRST, archive)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.recurring"));

        finance.remove("/recurring-incomes/" + id).andExpect(status().isNoContent());
        finance.patchJson("/accounts/" + FIRST, archive).andExpect(status().isOk());
        finance.putJson("/recurring-incomes/" + UUID.randomUUID(), finance.recurringIncome("Wypłata", today))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.archivedAccount"));
    }
}
