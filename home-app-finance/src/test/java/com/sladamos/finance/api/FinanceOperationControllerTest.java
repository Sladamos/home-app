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
class FinanceOperationControllerTest {

    private static final String CASH = FinanceApiClient.CASH;
    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;
    private String food;
    private String forMe;

    @BeforeEach
    void readKinds() throws Exception {
        finance = new FinanceApiClient(mockMvc);
        food = finance.kindNamed("Jedzenie");
        forMe = finance.kindNamed("Dla mnie");
    }

    private String kaufland() {
        return finance.operation(
                "Zakupy spożywcze",
                "\"type\":\"EXPENSE\",\"amount\":3000,\"fromAccountId\":\"" + FIRST
                        + "\",\"shop\":\" Kaufland \",\"markers\":[\"BIG\",\"UNEXPECTED\"],\"parts\":["
                        + "{\"kindId\":\"" + food
                        + "\",\"name\":\"jogurty, chleb\",\"purpose\":\"MUST\",\"amount\":2000},"
                        + "{\"kindId\":\"" + forMe
                        + "\",\"name\":\"cukierki\",\"purpose\":\"WANT\",\"amount\":1000}]");
    }

    @Test
    void startsWithoutOperations() throws Exception {
        finance.read("/operations").andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void savesAnExpenseWithItsPartsInOrder() throws Exception {
        String path = "/operations/" + UUID.randomUUID();

        finance.putJson(path, kaufland()).andExpect(status().isCreated());
        finance.putJson(path, kaufland()).andExpect(status().isOk());

        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].date").value("2026-12-09"))
                .andExpect(jsonPath("$[0].title").value("Zakupy spożywcze"))
                .andExpect(jsonPath("$[0].flow.type").value("EXPENSE"))
                .andExpect(jsonPath("$[0].flow.amount").value(3000))
                .andExpect(jsonPath("$[0].flow.fromAccountId").value(FIRST))
                .andExpect(jsonPath("$[0].flow.toAccountId", nullValue()))
                .andExpect(jsonPath("$[0].flow.shop").value("Kaufland"))
                .andExpect(jsonPath("$[0].flow.markers", contains("UNEXPECTED", "BIG")))
                .andExpect(jsonPath("$[0].flow.parts[*].name", contains("jogurty, chleb", "cukierki")))
                .andExpect(jsonPath("$[0].flow.parts[*].amount", contains(2000, 1000)))
                .andExpect(jsonPath("$[0].flow.parts[*].purpose", contains("MUST", "WANT")));
    }

    @Test
    void savesAnIncomeAndATransfer() throws Exception {
        finance.addOperation(finance.operation(
                "Wypłata",
                "\"type\":\"INCOME\",\"amount\":1000000,\"toAccountId\":\"" + FIRST
                        + "\",\"source\":\"SALARY\",\"purpose\":\"MUST\""));
        finance.addOperation(finance.transfer(10000, FIRST, CASH));

        finance.read("/operations")
                .andExpect(jsonPath("$[0].flow.type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].title").value(""))
                .andExpect(jsonPath("$[0].flow.fromAccountId").value(FIRST))
                .andExpect(jsonPath("$[0].flow.toAccountId").value(CASH))
                .andExpect(jsonPath("$[0].flow.source", nullValue()))
                .andExpect(jsonPath("$[0].flow.parts", empty()))
                .andExpect(jsonPath("$[1].flow.source").value("SALARY"))
                .andExpect(jsonPath("$[1].flow.purpose").value("MUST"));
    }

    @Test
    void showsTheNewestFirstAlsoWithinOneDay() throws Exception {
        String income = finance.income("Wpływ", 100, FIRST);
        String first = finance.addOperation(income);
        String second = finance.addOperation(income);
        String older = finance.addOperation(income.replace("2026-12-09", "2026-11-30"));

        finance.read("/operations").andExpect(jsonPath("$[*].id", contains(second, first, older)));
    }

    @Test
    void changesOnlyTheSentPartOfAnOperation() throws Exception {
        String path = "/operations/" + finance.addOperation(kaufland());

        finance.patchJson(path, "{\"title\":\"Kaufland\",\"description\":\"na święta\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Kaufland"))
                .andExpect(jsonPath("$.description").value("na święta"))
                .andExpect(jsonPath("$.date").value("2026-12-09"))
                .andExpect(jsonPath("$.flow.parts", hasSize(2)));
        finance.patchJson(path, "{\"description\":\"\"}")
                .andExpect(jsonPath("$.description").value(""));
    }

    @Test
    void replacesTheWholeFlowWhenItIsSent() throws Exception {
        String path = "/operations/" + finance.addOperation(kaufland());
        String transfer = "{\"flow\":{\"type\":\"TRANSFER\",\"amount\":500,\"fromAccountId\":\"" + CASH
                + "\",\"toAccountId\":\"" + FIRST + "\"}}";

        finance.patchJson(path, transfer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flow.type").value("TRANSFER"))
                .andExpect(jsonPath("$.flow.amount").value(500))
                .andExpect(jsonPath("$.flow.shop", nullValue()))
                .andExpect(jsonPath("$.flow.markers", empty()))
                .andExpect(jsonPath("$.flow.parts", empty()));
        finance.remove("/kinds/" + forMe).andExpect(status().isNoContent());
    }

    @Test
    void removesAnOperationAndRepeatsItQuietly() throws Exception {
        String path = "/operations/" + finance.addOperation(kaufland());

        finance.remove(path).andExpect(status().isNoContent());
        finance.remove(path).andExpect(status().isNoContent());

        finance.read("/operations").andExpect(jsonPath("$", empty()));
    }

    @Test
    void refusesUnknownPlacesAndKinds() throws Exception {
        String path = "/operations/" + UUID.randomUUID();
        String unknown = UUID.randomUUID().toString();

        finance.putJson(path, finance.income("Wypłata", 100, unknown))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownAccount"));
        finance.putJson(path, finance.expense(FIRST, finance.part(unknown, 100)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownKind"));
        finance.putJson(path, finance.transfer(100, FIRST, FIRST))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.sameAccount"));
    }

    @Test
    void refusesAnExpenseWhoseAmountDiffersFromItsParts() throws Exception {
        String wrongSum = kaufland().replace("\"amount\":3000", "\"amount\":3001");

        finance.putJson("/operations/" + UUID.randomUUID(), wrongSum)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.partsSum"));
    }

    @Test
    void explainsWrongValues() throws Exception {
        String path = "/operations/" + UUID.randomUUID();
        String withoutAmount = finance.operation("Wypłata", "\"type\":\"INCOME\",\"toAccountId\":\"" + FIRST + "\"");
        String withoutAccount = finance.operation("Wypłata", "\"type\":\"INCOME\",\"amount\":100");

        finance.putJson(path, finance.income("Wypłata", 0, FIRST))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson(path, finance.income(" ", 100, FIRST))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.title"));
        finance.putJson(path, withoutAmount)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson(path, withoutAccount)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.accountId"));
        finance.putJson(path, "{\"date\":\"2026-12-09\",\"title\":\"Wypłata\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.flow"));
        finance.putJson(path, finance.income("Wypłata", 100, FIRST).replace("2026-12-09", "wczoraj"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.request"));
        finance.patchJson(path, "{\"title\":\"X\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.notFound"));
    }
}
