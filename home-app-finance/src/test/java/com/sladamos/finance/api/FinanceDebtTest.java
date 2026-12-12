package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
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
class FinanceDebtTest {

    private static final String CASH = FinanceApiClient.CASH;
    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;
    private String fun;
    private String paulina;
    private String tomek;

    @BeforeEach
    void lendAndBorrow() throws Exception {
        finance = new FinanceApiClient(mockMvc);
        fun = finance.kindNamed("Rozrywka");
        paulina = finance.addOperation(finance.lent(30000, "Paulina", CASH));
        tomek = finance.addOperation(finance.borrowed(15000, "Tomek", FIRST));
    }

    private String loanFlow(long amount, String account) {
        return "{\"flow\":{\"type\":\"LENT\",\"amount\":" + amount + ",\"fromAccountId\":\"" + account
                + "\",\"person\":\"Paulina\"}}";
    }

    private void assertRefused(String json, String messageKey) throws Exception {
        finance.putJson("/operations/" + UUID.randomUUID(), json)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
    }

    @Test
    void keepsWhoOwesAndUntilWhen() throws Exception {
        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].flow.type").value("BORROWED"))
                .andExpect(jsonPath("$[0].flow.toAccountId").value(FIRST))
                .andExpect(jsonPath("$[0].flow.fromAccountId", nullValue()))
                .andExpect(jsonPath("$[1].flow.type").value("LENT"))
                .andExpect(jsonPath("$[1].flow.person").value("Paulina"))
                .andExpect(jsonPath("$[1].flow.dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$[1].flow.fromAccountId").value(CASH))
                .andExpect(jsonPath("$[1].flow.debtId", nullValue()));
    }

    @Test
    void settlesALoanWithMoneyAndAnExpense() throws Exception {
        finance.addOperation(finance.returned(20000, paulina, FIRST));
        finance.addOperation(finance.debtExpense(paulina, CASH, finance.part(fun, 10000)));

        finance.read("/operations")
                .andExpect(jsonPath("$[0].flow.type").value("EXPENSE"))
                .andExpect(jsonPath("$[0].flow.debtId").value(paulina))
                .andExpect(jsonPath("$[0].title").value(""))
                .andExpect(jsonPath("$[1].flow.type").value("RETURNED"))
                .andExpect(jsonPath("$[1].flow.toAccountId").value(FIRST))
                .andExpect(jsonPath("$[1].flow.debtId").value(paulina));
        assertRefused(finance.returned(1, paulina, FIRST), "finance.debt.tooMuch");
    }

    @Test
    void paysABorrowedLoanBackWithMoneyAndAnExpense() throws Exception {
        finance.addOperation(finance.paidBack(10000, tomek, CASH));
        finance.addOperation(finance.debtExpense(tomek, CASH, finance.part(fun, 5000)));

        assertRefused(finance.debtExpense(tomek, CASH, finance.part(fun, 1)), "finance.debt.tooMuch");
        assertRefused(finance.returned(1, tomek, CASH), "finance.debt.direction");
    }

    @Test
    void repeatsAndChangesASettlementWithoutCountingItTwice() throws Exception {
        String path = "/operations/" + UUID.randomUUID();

        finance.putJson(path, finance.returned(30000, paulina, FIRST)).andExpect(status().isCreated());
        finance.putJson(path, finance.returned(30000, paulina, FIRST)).andExpect(status().isOk());
        finance.putJson(path, finance.returned(30001, paulina, FIRST)).andExpect(status().isUnprocessableContent());
        finance.putJson(path, finance.returned(100, paulina, FIRST)).andExpect(status().isOk());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void changesALoanButNotBelowWhatWasSettled() throws Exception {
        finance.addOperation(finance.debtExpense(paulina, CASH, finance.part(fun, 10000)));
        String path = "/operations/" + paulina;

        finance.patchJson(path, loanFlow(9999, CASH))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.debt.tooMuch"));
        finance.patchJson(path, loanFlow(10000, FIRST)).andExpect(status().isOk());
        finance.patchJson(path, "{\"date\":\"2026-12-01\"}").andExpect(status().isOk());

        finance.read("/operations")
                .andExpect(jsonPath("$[?(@.flow.type == 'EXPENSE')].date", contains("2026-12-01")))
                .andExpect(jsonPath("$[?(@.flow.type == 'EXPENSE')].flow.fromAccountId", contains(FIRST)));
    }

    @Test
    void doesNotTurnASettledLoanIntoSomethingElse() throws Exception {
        finance.addOperation(finance.returned(100, paulina, FIRST));

        finance.patchJson(
                        "/operations/" + paulina,
                        "{\"flow\":{\"type\":\"TRANSFER\",\"amount\":500," + "\"fromAccountId\":\"" + CASH
                                + "\",\"toAccountId\":\"" + FIRST + "\"}}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.debt.unknown"));
    }

    @Test
    void removesALoanWithItsSettlementsAndLeavesTheOthers() throws Exception {
        finance.addOperation(finance.returned(20000, paulina, FIRST));
        finance.addOperation(finance.debtExpense(paulina, CASH, finance.part(fun, 10000)));

        finance.remove("/operations/" + paulina).andExpect(status().isNoContent());
        finance.read("/operations").andExpect(jsonPath("$[*].id", contains(tomek)));

        finance.remove("/operations/" + tomek).andExpect(status().isNoContent());
        finance.read("/operations").andExpect(jsonPath("$", empty()));
    }

    @Test
    void givesTheAmountBackToTheDebtWhenASettlementIsRemoved() throws Exception {
        String settlement = finance.addOperation(finance.returned(30000, paulina, FIRST));

        finance.remove("/operations/" + settlement).andExpect(status().isNoContent());

        finance.addOperation(finance.returned(30000, paulina, FIRST));
    }

    @Test
    void refusesUnknownDebtsAndIncompleteLoans() throws Exception {
        String unknown = UUID.randomUUID().toString();
        String withoutPerson = finance.lent(100, " ", CASH);
        String dueBefore = finance.lent(100, "Ania", CASH).replace("2026-12-20", "2026-12-08");

        assertRefused(finance.returned(100, unknown, FIRST), "finance.debt.unknown");
        assertRefused(finance.debtExpense(unknown, CASH, finance.part(fun, 100)), "finance.debt.unknown");
        assertRefused(dueBefore, "finance.debt.due");
        finance.putJson("/operations/" + UUID.randomUUID(), withoutPerson)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.person"));
        finance.putJson("/operations/" + UUID.randomUUID(), finance.returned(100, "", FIRST))
                .andExpect(status().isBadRequest());
    }

    @Test
    void keepsAnAccountUsedOnlyByALoan() throws Exception {
        String savings = finance.addAccount("Oszczędności", "SAVINGS");
        finance.addOperation(finance.lent(100, "Ania", savings));

        finance.remove("/accounts/" + savings).andExpect(status().isUnprocessableContent());
    }
}
