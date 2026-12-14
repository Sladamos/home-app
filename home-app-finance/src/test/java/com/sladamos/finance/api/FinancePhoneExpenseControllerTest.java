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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinancePhoneExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private String sendFromPhone(String text) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO finance.phone_expense (id, written_text, written_on) VALUES (?, ?, ?)",
                id,
                text,
                LocalDate.of(2026, 12, 13));
        return id.toString();
    }

    @Test
    void showsWaitingExpensesInTheOrderTheyCame() throws Exception {
        String first = sendFromPhone("kebab 32 gotówką");
        sendFromPhone("lidl 80");

        finance.read("/phone-expenses")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text", contains("kebab 32 gotówką", "lidl 80")))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[0].writtenOn").value("2026-12-13"));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void stopsWaitingOnceItIsSavedAsAnOperation() throws Exception {
        String approved = sendFromPhone("kebab 32");
        sendFromPhone("lidl 80");
        String part = finance.part(finance.kindNamed("Jedzenie"), 3_200);

        finance.putJson("/operations/" + approved, finance.expense(FinanceApiClient.FIRST_ACCOUNT, part))
                .andExpect(status().isCreated());

        finance.read("/phone-expenses").andExpect(jsonPath("$[*].text", contains("lidl 80")));
        finance.read("/operations").andExpect(jsonPath("$[*].id", contains(approved)));
    }

    @Test
    void keepsWaitingWhenTheOperationIsRefused() throws Exception {
        String id = sendFromPhone("kebab 32");
        String part = finance.part(UUID.randomUUID().toString(), 3_200);

        finance.putJson("/operations/" + id, finance.expense(FinanceApiClient.FIRST_ACCOUNT, part))
                .andExpect(status().isUnprocessableContent());

        finance.read("/phone-expenses").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void removesASkippedExpenseOnce() throws Exception {
        String skipped = sendFromPhone("kebab 32");
        sendFromPhone("lidl 80");

        finance.remove("/phone-expenses/" + skipped).andExpect(status().isNoContent());
        finance.remove("/phone-expenses/" + skipped).andExpect(status().isNoContent());

        finance.read("/phone-expenses").andExpect(jsonPath("$[*].text", contains("lidl 80")));
    }

    @Test
    void keepsWaitingExpensesWhenABackupIsRestored() throws Exception {
        byte[] backup = finance.read("/backup").andReturn().getResponse().getContentAsByteArray();
        sendFromPhone("kebab 32");

        finance.restore(backup).andExpect(status().is2xxSuccessful());

        finance.read("/phone-expenses").andExpect(jsonPath("$", hasSize(1)));
    }
}
