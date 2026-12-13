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
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceRefundTest {

    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;
    private static final String CASH = FinanceApiClient.CASH;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private void assertRefused(String json, String messageKey) throws Exception {
        finance.putJson("/operations/" + UUID.randomUUID(), json)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void returnsOneItemToAnotherAccount() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String clothes = finance.kindNamed("Ubiór");
        String parts = finance.part(food, 5_000) + "," + finance.part(clothes, 10_000);
        String expense = finance.addOperation(finance.expense(FIRST, parts));

        String refund = finance.addOperation(finance.refund(expense, CASH, finance.part(clothes, 10_000)));

        finance.read("/operations")
                .andExpect(jsonPath("$[0].id").value(refund))
                .andExpect(jsonPath("$[0].flow.type").value("REFUND"))
                .andExpect(jsonPath("$[0].flow.amount").value(10_000))
                .andExpect(jsonPath("$[0].flow.toAccountId").value(CASH))
                .andExpect(jsonPath("$[0].flow.expenseId").value(expense))
                .andExpect(jsonPath("$[0].flow.parts[0].kindId").value(clothes));
    }

    @Test
    void doesNotReturnMoreThanWasPaidForTheItem() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String clothes = finance.kindNamed("Ubiór");
        String expense = finance.addOperation(finance.expense(FIRST, finance.part(food, 5_000)));
        String first = finance.addOperation(finance.refund(expense, FIRST, finance.part(food, 3_000)));

        assertRefused(finance.refund(expense, FIRST, finance.part(food, 2_001)), "finance.refund.tooMuch");
        assertRefused(finance.refund(expense, FIRST, finance.part(clothes, 1)), "finance.refund.tooMuch");
        finance.putJson("/operations/" + first, finance.refund(expense, FIRST, finance.part(food, 5_000)))
                .andExpect(status().isOk());
    }

    @Test
    void returnsOnlyOrdinaryExpenses() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String income = finance.addOperation(finance.income("Wypłata", 5_000, FIRST));
        String loan = finance.addOperation(finance.lent(5_000, "Paulina", CASH));
        String converted = finance.addOperation(finance.debtExpense(loan, CASH, finance.part(food, 5_000)));
        String unknown = UUID.randomUUID().toString();

        assertRefused(finance.refund(income, FIRST, finance.part(food, 100)), "finance.refund.unknown");
        assertRefused(finance.refund(converted, FIRST, finance.part(food, 100)), "finance.refund.unknown");
        assertRefused(finance.refund(unknown, FIRST, finance.part(food, 100)), "finance.refund.unknown");
    }

    @Test
    void doesNotReturnBeforeBuying() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String expense = finance.addOperation(finance.expense(FIRST, finance.part(food, 5_000)));
        String early = finance.refund(expense, FIRST, finance.part(food, 100)).replace("2026-12-09", "2026-12-08");

        assertRefused(early, "finance.refund.tooEarly");
    }

    @Test
    void keepsTheExpenseBigEnoughForItsRefunds() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String expense = finance.addOperation(finance.expense(FIRST, finance.part(food, 5_000)));
        finance.addOperation(finance.refund(expense, FIRST, finance.part(food, 3_000)));

        finance.putJson("/operations/" + expense, finance.expense(FIRST, finance.part(food, 2_000)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.refund.tooMuch"));
        finance.putJson("/operations/" + expense, finance.expense(CASH, finance.part(food, 3_000)))
                .andExpect(status().isOk());
    }

    @Test
    void removesRefundsTogetherWithTheExpense() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String expense = finance.addOperation(finance.expense(FIRST, finance.part(food, 5_000)));
        finance.addOperation(finance.refund(expense, FIRST, finance.part(food, 3_000)));

        finance.remove("/operations/" + expense).andExpect(status().isNoContent());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
    }
}
