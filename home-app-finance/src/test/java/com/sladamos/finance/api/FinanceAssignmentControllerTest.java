package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceAssignmentControllerTest {

    private static final String CASH = FinanceApiClient.CASH;
    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    @Test
    void keepsAssignmentsOfAccountsAndCash() throws Exception {
        finance.addAssignment(finance.assignment(FIRST, "MUST", 300_000));
        finance.addAssignment(finance.assignment(CASH, "WANT", 5_000));

        finance.read("/assignments")
                .andExpect(jsonPath("$[*].accountId", contains(CASH, FIRST)))
                .andExpect(jsonPath("$[*].purpose", contains("WANT", "MUST")))
                .andExpect(jsonPath("$[*].amount", contains(5_000, 300_000)))
                .andExpect(jsonPath("$[0].date").value("2026-12-09"));
    }

    @Test
    void sendingTheSameAssignmentAgainKeepsOne() throws Exception {
        String path = "/assignments/" + UUID.randomUUID();

        finance.putJson(path, finance.assignment(FIRST, "MUST", 100)).andExpect(status().isCreated());
        finance.putJson(path, finance.assignment(FIRST, "WANT", 200)).andExpect(status().isOk());

        finance.read("/assignments")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].purpose").value("WANT"))
                .andExpect(jsonPath("$[0].amount").value(200));
    }

    @Test
    void removesAnAssignmentAndRepeatsItSafely() throws Exception {
        String id = finance.addAssignment(finance.assignment(FIRST, "MUST", 100));

        finance.remove("/assignments/" + id).andExpect(status().isNoContent());
        finance.remove("/assignments/" + id).andExpect(status().isNoContent());

        finance.read("/assignments").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesSavingsAndUnknownAccounts() throws Exception {
        String savings = finance.addAccount("Skarbonka", "SAVINGS");
        String unknown = UUID.randomUUID().toString();

        finance.putJson("/assignments/" + UUID.randomUUID(), finance.assignment(savings, "MUST", 100))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.assignment.account"));
        finance.putJson("/assignments/" + UUID.randomUUID(), finance.assignment(unknown, "MUST", 100))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownAccount"));
    }

    @ParameterizedTest
    @CsvSource({
        "purpose, finance.validation.purpose",
        "amount, finance.validation.amount",
        "date, finance.validation.date",
        "accountId, finance.validation.accountId"
    })
    void needsEveryField(String field, String messageKey) throws Exception {
        String json = finance.assignment(FIRST, "MUST", 100).replace("\"" + field + "\"", "\"missing\"");

        finance.putJson("/assignments/" + UUID.randomUUID(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void refusesAnAmountOfZero() throws Exception {
        finance.putJson("/assignments/" + UUID.randomUUID(), finance.assignment(FIRST, "MUST", 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
    }

    @Test
    void doesNotRemoveAnAccountWithAnAssignment() throws Exception {
        String account = finance.addAccount("Wspólne", "CURRENT");
        finance.addAssignment(finance.assignment(account, "MUST", 100));

        finance.remove("/accounts/" + account)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.used"));
    }
}
