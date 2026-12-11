package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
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
class FinanceAccountControllerTest {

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
    void startsWithCashAndOneAccount() throws Exception {
        finance.read("/accounts")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(FIRST, CASH)))
                .andExpect(jsonPath("$[*].type", contains("CURRENT", "CASH")))
                .andExpect(jsonPath("$[*].archived", contains(false, false)));
    }

    @Test
    void createsAnAccountOnceAtTheEnd() throws Exception {
        String path = "/accounts/" + UUID.randomUUID();
        String millennium = finance.account(" Millennium ", "CURRENT");

        finance.putJson(path, millennium)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Millennium"));
        finance.putJson(path, millennium).andExpect(status().isOk());

        finance.read("/accounts")
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].name").value("Millennium"));
    }

    @Test
    void changesOnlyWhatWasSent() throws Exception {
        String path = "/accounts/" + finance.addAccount("Millennium", "CURRENT");

        finance.patchJson(path, "{\"archived\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(true))
                .andExpect(jsonPath("$.name").value("Millennium"));
        finance.patchJson(path, "{\"name\":\"mBank\",\"type\":\"SAVINGS\"}")
                .andExpect(jsonPath("$.archived").value(true))
                .andExpect(jsonPath("$.name").value("mBank"))
                .andExpect(jsonPath("$.icon").value("bank"))
                .andExpect(jsonPath("$.type").value("SAVINGS"));
    }

    @Test
    void keepsTheOrderChosenByTheOwner() throws Exception {
        String millennium = finance.addAccount("Millennium", "CURRENT");
        String order = "{\"accountIds\":[\"" + CASH + "\",\"" + millennium + "\",\"" + FIRST + "\"]}";

        finance.putJson("/accounts/order", order).andExpect(status().isNoContent());
        finance.putJson("/accounts/order", order).andExpect(status().isNoContent());

        finance.read("/accounts").andExpect(jsonPath("$[*].id", contains(CASH, millennium, FIRST)));
    }

    @Test
    void refusesAnOrderThatMissesOrRepeatsAnAccount() throws Exception {
        finance.putJson("/accounts/order", "{\"accountIds\":[\"" + CASH + "\"]}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.order"));
        finance.putJson("/accounts/order", "{\"accountIds\":[\"" + CASH + "\",\"" + CASH + "\",\"" + FIRST + "\"]}")
                .andExpect(status().isUnprocessableContent());
        finance.putJson("/accounts/order", "{}").andExpect(status().isUnprocessableContent());
    }

    @Test
    void removesAnUnusedAccountAndRepeatsItQuietly() throws Exception {
        String id = finance.addAccount("Pomyłka", "CURRENT");

        finance.remove("/accounts/" + id).andExpect(status().isNoContent());
        finance.remove("/accounts/" + id).andExpect(status().isNoContent());

        finance.read("/accounts").andExpect(jsonPath("$[*].id", not(hasItem(id))));
    }

    @Test
    void keepsAnAccountWithHistory() throws Exception {
        String id = finance.addAccount("Millennium", "CURRENT");
        finance.addOperation(finance.income("Wypłata", 1000000, id));

        finance.remove("/accounts/" + id)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.used"));
    }

    @Test
    void neverChangesCashAndHasOnlyOne() throws Exception {
        String account = finance.addAccount("Portfel", "CURRENT");

        finance.patchJson("/accounts/" + CASH, "{\"archived\":true}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.cash"));
        finance.remove("/accounts/" + CASH).andExpect(status().isUnprocessableContent());
        finance.putJson("/accounts/" + CASH, finance.account("Konto 2", "CURRENT"))
                .andExpect(status().isUnprocessableContent());
        finance.putJson("/accounts/" + UUID.randomUUID(), finance.account("Skarpeta", "CASH"))
                .andExpect(status().isUnprocessableContent());
        finance.patchJson("/accounts/" + account, "{\"type\":\"CASH\"}").andExpect(status().isUnprocessableContent());
    }

    @Test
    void explainsWrongRequests() throws Exception {
        String missing = "/accounts/" + UUID.randomUUID();
        finance.addAccount("Millennium", "CURRENT");

        finance.putJson(missing, finance.account("MILLENNIUM", "SAVINGS"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.nameTaken"));
        finance.putJson(missing, finance.account(" ", "CURRENT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.name"));
        finance.putJson(missing, "{\"name\":\"X\",\"icon\":\"bank\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.accountType"));
        finance.putJson(missing, finance.account("X", "YACHT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.request"));
        finance.patchJson(missing, "{\"name\":\"X\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("finance.account.notFound"));
    }
}
