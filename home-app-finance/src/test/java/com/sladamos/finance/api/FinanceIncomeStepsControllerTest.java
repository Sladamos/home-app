package com.sladamos.finance.api;

import static org.hamcrest.Matchers.containsInAnyOrder;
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
class FinanceIncomeStepsControllerTest {

    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    private String flat;

    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void createClient() throws Exception {
        finance = new FinanceApiClient(mockMvc);
        flat = finance.addAccount("Mieszkanie", "SAVINGS");
    }

    private String salaryWith(String steps) {
        String salary = finance.recurringIncome("Wypłata", today);
        return salary.substring(0, salary.length() - 1) + ",\"steps\":[" + steps + "]}";
    }

    private String transfer(String accountId, long amount) {
        return "{\"type\":\"TRANSFER\",\"amount\":" + amount + ",\"accountId\":\"" + accountId + "\"}";
    }

    private String assignment(String purpose, long amount) {
        return "{\"type\":\"ASSIGNMENT\",\"amount\":" + amount + ",\"purpose\":\"" + purpose + "\"}";
    }

    private String put(String json) throws Exception {
        String id = UUID.randomUUID().toString();
        finance.putJson("/recurring-incomes/" + id, json).andExpect(status().isCreated());
        return id;
    }

    private ResultActions book(String id, String json) throws Exception {
        return finance.putJson("/recurring-incomes/" + id + "/booked-months/" + YearMonth.from(today), json);
    }

    @Test
    void approvingTheSalaryAlsoTransfersAndAssignsWhatWasPlanned() throws Exception {
        String id = put(salaryWith(transfer(flat, 200_000) + "," + assignment("WANT", 100_000)));
        finance.read("/recurring-incomes")
                .andExpect(jsonPath("$[0].steps[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].steps[0].accountId").value(flat))
                .andExpect(jsonPath("$[0].steps[1].purpose").value("WANT"))
                .andExpect(jsonPath("$[0].steps[1].amount").value(100_000));

        book(id, "{\"date\":\"" + today + "\",\"amount\":1000000}").andExpect(status().isCreated());
        book(id, "{\"date\":\"" + today + "\",\"amount\":1000000}").andExpect(status().isOk());

        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].flow.type", containsInAnyOrder("INCOME", "TRANSFER")))
                .andExpect(
                        jsonPath("$[?(@.flow.type == 'TRANSFER')].flow.amount").value(200_000))
                .andExpect(jsonPath("$[?(@.flow.type == 'TRANSFER')].flow.fromAccountId")
                        .value(FIRST))
                .andExpect(jsonPath("$[?(@.flow.type == 'TRANSFER')].flow.toAccountId")
                        .value(flat))
                .andExpect(jsonPath("$[?(@.flow.type == 'TRANSFER')].date").value(today.toString()));
        finance.read("/assignments")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].accountId").value(FIRST))
                .andExpect(jsonPath("$[0].purpose").value("WANT"))
                .andExpect(jsonPath("$[0].amount").value(100_000))
                .andExpect(jsonPath("$[0].date").value(today.toString()));
    }

    @Test
    void takesTheStepsCorrectedForTheMonth() throws Exception {
        String id = put(salaryWith(transfer(flat, 200_000) + "," + assignment("WANT", 100_000)));

        book(id, "{\"date\":\"" + today + "\",\"amount\":1000000,\"steps\":[" + transfer(flat, 150_000) + "]}")
                .andExpect(status().isCreated());

        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(
                        jsonPath("$[?(@.flow.type == 'TRANSFER')].flow.amount").value(150_000));
        finance.read("/assignments").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/recurring-incomes").andExpect(jsonPath("$[0].steps", hasSize(2)));
    }

    @Test
    void skippingTheSalarySkipsItsSteps() throws Exception {
        String id = put(salaryWith(transfer(flat, 200_000)));

        finance.putJson("/recurring-incomes/" + id + "/skipped-months/" + YearMonth.from(today), "{}")
                .andExpect(status().isCreated());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesStepsThatCannotHappen() throws Exception {
        String path = "/recurring-incomes/" + UUID.randomUUID();

        finance.putJson(path, salaryWith(transfer(FIRST, 1_000)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.sameAccount"));
        finance.putJson(path, salaryWith(transfer(UUID.randomUUID().toString(), 1_000)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownAccount"));
        finance.putJson(path, salaryWith("{\"type\":\"TRANSFER\",\"amount\":1000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.account"));
        finance.putJson(path, salaryWith("{\"type\":\"ASSIGNMENT\",\"amount\":1000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.purpose"));
        finance.putJson(path, salaryWith(assignment("MUST", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        String onSavings = finance.recurringIncome("Odsetki", today).replace(FIRST, flat);
        finance.putJson(
                        path,
                        onSavings.substring(0, onSavings.length() - 1) + ",\"steps\":[" + assignment("MUST", 1_000)
                                + "]}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.assignment.account"));
        finance.read("/recurring-incomes").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void keepsTheAccountTheSalaryTransfersTo() throws Exception {
        put(salaryWith(transfer(flat, 200_000)));

        finance.patchJson("/accounts/" + flat, "{\"archived\":true}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.recurring"));
    }

    @Test
    void readsASalaryWithoutSteps() throws Exception {
        put(finance.recurringIncome("Wypłata", today));

        finance.read("/recurring-incomes").andExpect(jsonPath("$[0].steps", hasSize(0)));
    }

    @Test
    void neverSendsOnMoreThanCameIn() throws Exception {
        String path = "/recurring-incomes/" + UUID.randomUUID();
        finance.putJson(path, salaryWith(transfer(flat, 900_000) + "," + assignment("WANT", 100_001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.stepsAboveIncome"));
        String id = put(salaryWith(transfer(flat, 900_000) + "," + assignment("WANT", 100_000)));

        book(id, "{\"date\":\"" + today + "\",\"amount\":500000}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.stepsAboveIncome"));
        book(id, "{\"date\":\"" + today + "\",\"amount\":500000,\"steps\":[" + transfer(flat, 500_001) + "]}")
                .andExpect(status().isBadRequest());
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));

        book(id, "{\"date\":\"" + today + "\",\"amount\":500000,\"steps\":[" + transfer(flat, 500_000) + "]}")
                .andExpect(status().isCreated());
        finance.read("/operations").andExpect(jsonPath("$", hasSize(2)));
    }
}
