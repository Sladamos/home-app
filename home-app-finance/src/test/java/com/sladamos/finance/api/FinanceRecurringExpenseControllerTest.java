package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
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
class FinanceRecurringExpenseControllerTest {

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
        finance.putJson("/recurring-expenses/" + id, json).andExpect(status().isCreated());
        return id;
    }

    private ResultActions book(String id, LocalDate date, long amount) throws Exception {
        String json = "{\"date\":\"" + date + "\",\"amount\":" + amount + "}";
        return finance.putJson("/recurring-expenses/" + id + "/booked-months/" + YearMonth.from(date), json);
    }

    private ResultActions skip(String id, LocalDate date) throws Exception {
        return finance.putJson("/recurring-expenses/" + id + "/skipped-months/" + YearMonth.from(date), "{}");
    }

    private void assertNextDate(LocalDate expected) throws Exception {
        finance.read("/recurring-expenses").andExpect(jsonPath("$[0].nextDate").value(expected.toString()));
    }

    @Test
    void waitsForItsDay() throws Exception {
        String bills = finance.kindNamed("Opłaty");
        put(finance.recurringExpense("Spotify", bills, today.plusDays(1)));

        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/recurring-expenses")
                .andExpect(jsonPath("$[*].title", contains("Spotify")))
                .andExpect(jsonPath("$[0].amount").value(5_000))
                .andExpect(jsonPath("$[0].kindId").value(bills))
                .andExpect(jsonPath("$[0].nextDate").value(today.plusDays(1).toString()));
    }

    @Test
    void waitsForACheckInsteadOfBookingItself() throws Exception {
        LocalDate first = today.minusMonths(2).withDayOfMonth(1);
        String id = put(finance.recurringExpense("Czynsz", finance.kindNamed("Opłaty"), first));

        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
        assertNextDate(first);

        book(id, first, 5_000).andExpect(status().isCreated());
        book(id, first, 5_000).andExpect(status().isOk());

        finance.read("/operations")
                .andExpect(jsonPath("$[*].date", contains(first.toString())))
                .andExpect(jsonPath("$[0].title").value("Czynsz"))
                .andExpect(jsonPath("$[0].flow.type").value("EXPENSE"))
                .andExpect(jsonPath("$[0].flow.amount").value(5_000))
                .andExpect(jsonPath("$[0].flow.fromAccountId").value(FIRST));
        assertNextDate(first.plusMonths(1));
    }

    @Test
    void booksTheCorrectedAmountAndDate() throws Exception {
        LocalDate first = today.minusMonths(1).withDayOfMonth(10);
        String id = put(finance.recurringExpense("Prąd", finance.kindNamed("Opłaty"), first));

        book(id, first.plusDays(3), 6_150).andExpect(status().isCreated());

        finance.read("/operations")
                .andExpect(jsonPath("$[0].date").value(first.plusDays(3).toString()))
                .andExpect(jsonPath("$[0].flow.amount").value(6_150))
                .andExpect(jsonPath("$[0].flow.parts[0].amount").value(6_150));
        assertNextDate(first.plusMonths(1));
    }

    @Test
    void skipsAMonthWithoutAnExpense() throws Exception {
        LocalDate first = today.minusMonths(1).withDayOfMonth(1);
        String id = put(finance.recurringExpense("Prąd", finance.kindNamed("Opłaty"), first));

        skip(id, first).andExpect(status().isCreated());
        skip(id, first).andExpect(status().isOk());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
        assertNextDate(first.plusMonths(1));
    }

    @Test
    void refusesAMonthThatDoesNotWait() throws Exception {
        LocalDate first = today.plusDays(1);
        String id = put(finance.recurringExpense("Prąd", finance.kindNamed("Opłaty"), first));

        book(id, first, 5_000)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.notDue"));
        skip(id, first.plusMonths(1))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.notDue"));
        finance.putJson("/recurring-expenses/" + id + "/skipped-months/2026-13", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.month"));
        finance.putJson("/recurring-expenses/" + id + "/booked-months/" + YearMonth.from(first), "{\"amount\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.date"));
        finance.putJson(
                        "/recurring-expenses/" + id + "/booked-months/" + YearMonth.from(first),
                        "{\"date\":\"" + first + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        book(UUID.randomUUID().toString(), today, 5_000).andExpect(status().isNotFound());
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
        assertNextDate(first);
    }

    @Test
    void keepsBookedMonthsWhenItIsChanged() throws Exception {
        LocalDate first = today.minusMonths(1).withDayOfMonth(1);
        String bills = finance.kindNamed("Opłaty");
        String id = put(finance.recurringExpense("Prąd", bills, first));
        book(id, first, 5_000).andExpect(status().isCreated());

        finance.putJson("/recurring-expenses/" + id, finance.recurringExpense("Prąd i gaz", bills, first))
                .andExpect(status().isOk());

        assertNextDate(first.plusMonths(1));
        finance.read("/operations").andExpect(jsonPath("$[*].title", contains("Prąd")));
    }

    @Test
    void startsOnTheChosenDayNotBeforeTheStart() throws Exception {
        LocalDate start = today.plusMonths(1).withDayOfMonth(13);
        String bills = finance.kindNamed("Opłaty");
        String id = put(finance.recurringExpense("Prąd", bills, start, 10));
        assertNextDate(start.plusMonths(1).withDayOfMonth(10));

        finance.putJson("/recurring-expenses/" + id, finance.recurringExpense("Prąd", bills, start, 20))
                .andExpect(status().isOk());

        assertNextDate(start.plusMonths(1).withDayOfMonth(20));
        finance.read("/recurring-expenses")
                .andExpect(jsonPath("$[0].dayOfMonth").value(20))
                .andExpect(jsonPath("$[0].startDate").value(start.toString()));
    }

    @Test
    void changesTheDayOfMonthsNotBookedYet() throws Exception {
        LocalDate start = today.minusMonths(1).withDayOfMonth(1);
        LocalDate next = today.plusMonths(1);
        String bills = finance.kindNamed("Opłaty");
        String id = put(finance.recurringExpense("Prąd", bills, start));
        book(id, start, 5_000).andExpect(status().isCreated());
        book(id, start.plusMonths(1), 5_000).andExpect(status().isCreated());

        finance.putJson("/recurring-expenses/" + id, finance.recurringExpense("Prąd", bills, start, 31))
                .andExpect(status().isOk());

        assertNextDate(next.withDayOfMonth(next.lengthOfMonth()));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void goesOnAfterItIsBroughtBack() throws Exception {
        LocalDate start = today.minusMonths(1).withDayOfMonth(1);
        String json = finance.recurringExpense("Prąd", finance.kindNamed("Opłaty"), start);
        String id = put(json);
        book(id, start, 5_000).andExpect(status().isCreated());
        finance.remove("/recurring-expenses/" + id);

        LocalDate next = start.plusMonths(1);
        String resumed = json.replace("{\"title\"", "{\"resumedFrom\":\"" + next + "\",\"title\"");
        finance.putJson("/recurring-expenses/" + id, resumed).andExpect(status().isCreated());

        assertNextDate(next);
        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void keepsBookedExpensesAfterItIsRemoved() throws Exception {
        String id = put(finance.recurringExpense("Czynsz", finance.kindNamed("Opłaty"), today));
        book(id, today, 5_000).andExpect(status().isCreated());

        finance.remove("/recurring-expenses/" + id).andExpect(status().isNoContent());
        finance.remove("/recurring-expenses/" + id).andExpect(status().isNoContent());

        finance.read("/recurring-expenses").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusesWrongData() throws Exception {
        String bills = finance.kindNamed("Opłaty");
        String path = "/recurring-expenses/" + UUID.randomUUID();
        String correct = finance.recurringExpense("Czynsz", bills, today);

        finance.putJson(path, finance.recurringExpense(" ", bills, today))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.title"));
        finance.putJson(path, correct.replace("startDate", "missing"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.date"));
        for (String wrongDay : List.of("0", "32", "null")) {
            finance.putJson(path, correct.replaceFirst("\"dayOfMonth\":\\d+", "\"dayOfMonth\":" + wrongDay))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.messageKey").value("finance.validation.dayOfMonth"));
        }
        finance.putJson(path, correct.replace("\"amount\"", "\"missing\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.amount"));
        finance.putJson(path, finance.recurringExpense("Czynsz", bills, today.minusMonths(13)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.tooEarly"));
        finance.putJson(
                        path,
                        finance.recurringExpense("Czynsz", UUID.randomUUID().toString(), today))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownKind"));
        finance.read("/recurring-expenses").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void keepsItsKindAndAccount() throws Exception {
        String trips = finance.kindNamed("Wycieczki");
        put(finance.recurringExpense("Klub", trips, today.plusDays(1)));

        finance.remove("/kinds/" + trips)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.kind.used"));
        finance.remove("/accounts/" + FIRST)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.used"));
    }

    @Test
    void keepsItsAccountFromBeingArchived() throws Exception {
        String bills = finance.kindNamed("Opłaty");
        String id = put(finance.recurringExpense("Spotify", bills, today.plusDays(1)));
        String archive = "{\"archived\":true}";

        finance.patchJson("/accounts/" + FIRST, archive)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.account.recurring"));
        finance.read("/accounts").andExpect(jsonPath("$[?(@.id == '" + FIRST + "')].archived", contains(false)));
        finance.patchJson("/accounts/" + FIRST, "{\"name\":\"Nowa nazwa\"}").andExpect(status().isOk());

        finance.remove("/recurring-expenses/" + id).andExpect(status().isNoContent());
        finance.patchJson("/accounts/" + FIRST, archive).andExpect(status().isOk());
    }

    @Test
    void refusesAnArchivedAccount() throws Exception {
        String bills = finance.kindNamed("Opłaty");
        finance.patchJson("/accounts/" + FIRST, "{\"archived\":true}").andExpect(status().isOk());

        finance.putJson("/recurring-expenses/" + UUID.randomUUID(), finance.recurringExpense("Spotify", bills, today))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.recurring.archivedAccount"));
        finance.read("/recurring-expenses").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/operations").andExpect(jsonPath("$", hasSize(0)));
    }
}
