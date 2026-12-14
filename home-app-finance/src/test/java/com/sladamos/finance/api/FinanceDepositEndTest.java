package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.time.LocalDate;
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
class FinanceDepositEndTest {

    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;
    private String deposit;

    @BeforeEach
    void openDeposit() throws Exception {
        finance = new FinanceApiClient(mockMvc);
        deposit = finance.addAccount("Millennium lokata", "DEPOSIT");
        finance.addOperation(finance.transfer(100000, FIRST, deposit));
    }

    private String ending(long returned, long interest) {
        return "{\"transferId\":\"" + UUID.randomUUID() + "\",\"interestId\":\"" + UUID.randomUUID()
                + "\",\"date\":\"2026-12-10\",\"toAccountId\":\"" + FIRST + "\",\"returnedAmount\":" + returned
                + ",\"interest\":" + interest + ",\"interestTitle\":\"Odsetki\"}";
    }

    private String path(String account) {
        return "/accounts/" + account + "/deposit-end";
    }

    @Test
    void returnsTheMoneyAddsTheInterestAndArchivesTheDepositOnce() throws Exception {
        String ending = ending(102517, 2517);

        finance.putJson(path(deposit), ending).andExpect(status().isNoContent());
        finance.putJson(path(deposit), ending).andExpect(status().isNoContent());

        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].title").value("Odsetki"))
                .andExpect(jsonPath("$[0].flow.source").value("INTEREST"))
                .andExpect(jsonPath("$[0].flow.amount").value(2517))
                .andExpect(jsonPath("$[0].flow.toAccountId").value(FIRST))
                .andExpect(jsonPath("$[1].flow.type").value("TRANSFER"))
                .andExpect(jsonPath("$[1].flow.amount").value(100000))
                .andExpect(jsonPath("$[1].flow.fromAccountId").value(deposit));
        finance.read("/accounts").andExpect(jsonPath("$[?(@.id == '" + deposit + "')].archived", contains(true)));
    }

    @Test
    void addsNoInterestWhenThereWasNone() throws Exception {
        finance.putJson(path(deposit), ending(100000, 0)).andExpect(status().isNoContent());

        finance.read("/operations").andExpect(jsonPath("$[*].flow.type", contains("TRANSFER", "TRANSFER")));
    }

    @Test
    void refusesWrongInterestAndLeavesTheDepositOpen() throws Exception {
        finance.putJson(path(deposit), ending(2517, 2517))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.deposit.interest"));
        finance.putJson(path(deposit), ending(2517, -1)).andExpect(status().isUnprocessableContent());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
        finance.read("/accounts").andExpect(jsonPath("$[?(@.id == '" + deposit + "')].archived", contains(false)));
    }

    @Test
    void staysOpenWhileARecurringExpenseUsesIt() throws Exception {
        String bills = finance.kindNamed("Opłaty");
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        String recurring = finance.recurringExpense("Spotify", bills, tomorrow).replace(FIRST, deposit);
        finance.putJson("/recurring-expenses/" + UUID.randomUUID(), recurring).andExpect(status().isCreated());

        finance.putJson(path(deposit), ending(100000, 0))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.recurring"));

        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
        finance.read("/accounts").andExpect(jsonPath("$[?(@.id == '" + deposit + "')].archived", contains(false)));
    }

    @Test
    void endsOnlyAnOpenDeposit() throws Exception {
        String bonds = finance.addAccount("Obligacje", "INVESTMENT");
        String missing = UUID.randomUUID().toString();

        finance.putJson(path(bonds), ending(100, 0))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.deposit.notOpen"));
        finance.putJson(path(deposit), ending(100000, 0)).andExpect(status().isNoContent());
        finance.putJson(path(deposit), ending(100000, 0)).andExpect(status().isUnprocessableContent());
        finance.putJson(path(missing), ending(100, 0)).andExpect(status().isNotFound());
    }
}
