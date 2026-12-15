package com.sladamos.finance.api;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceJoinedOperationsTest {

    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;
    private static final String CASH = FinanceApiClient.CASH;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private ResultActions join(String keptId, String joinedId) throws Exception {
        return finance.putJson("/operations/" + keptId + "/joined-operations/" + joinedId, "{}");
    }

    private void assertRefused(String keptId, String joinedId, String messageKey) throws Exception {
        join(keptId, joinedId)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void joinsTwoRidesOfOneDayIntoOneExpense() throws Exception {
        String transport = finance.kindNamed("Transport");
        String food = finance.kindNamed("Jedzenie");
        String first = finance.addOperation(finance.expense(CASH, finance.part(transport, 1_000)));
        String second = finance.addOperation(
                finance.expense(CASH, finance.part(transport, 1_200) + "," + finance.part(food, 500)));

        join(first, second)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(first))
                .andExpect(jsonPath("$.flow.amount").value(2_700))
                .andExpect(jsonPath("$.flow.parts", hasSize(2)))
                .andExpect(jsonPath("$.flow.parts[0].kindId").value(transport))
                .andExpect(jsonPath("$.flow.parts[0].amount").value(2_200))
                .andExpect(jsonPath("$.flow.parts[1].kindId").value(food));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void joinsOnlyOrdinaryExpensesOfOneDayAndAccount() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String cash = finance.addOperation(finance.expense(CASH, finance.part(food, 1_000)));
        String bank = finance.addOperation(finance.expense(FIRST, finance.part(food, 1_000)));
        String later = finance.addOperation(
                finance.expense(CASH, finance.part(food, 1_000)).replace("2026-12-09", "2026-12-10"));
        String income = finance.addOperation(finance.income("Wypłata", 5_000, CASH));
        String loan = finance.addOperation(finance.lent(5_000, "Paulina", CASH));
        String converted = finance.addOperation(finance.debtExpense(loan, CASH, finance.part(food, 5_000)));

        assertRefused(cash, bank, "finance.join.otherAccount");
        assertRefused(cash, later, "finance.join.otherDay");
        assertRefused(cash, income, "finance.join.onlyExpenses");
        assertRefused(converted, cash, "finance.join.onlyExpenses");
        assertRefused(cash, cash, "finance.join.itself");
        join(cash, UUID.randomUUID().toString()).andExpect(status().isNotFound());
        finance.read("/operations").andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    void keepsAnExpenseWithReturnedGoods() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String kept = finance.addOperation(finance.expense(CASH, finance.part(food, 1_000)));
        String returned = finance.addOperation(finance.expense(CASH, finance.part(food, 3_000)));
        finance.addOperation(finance.refund(returned, CASH, finance.part(food, 1_000)));

        assertRefused(kept, returned, "finance.join.returned");
        join(returned, kept)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flow.amount").value(4_000));
    }
}
