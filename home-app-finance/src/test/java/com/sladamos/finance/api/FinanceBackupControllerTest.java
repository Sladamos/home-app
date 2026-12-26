package com.sladamos.finance.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceBackupControllerTest {

    private static final String CASH = FinanceApiClient.CASH;
    private static final String FIRST = FinanceApiClient.FIRST_ACCOUNT;

    @Autowired
    private MockMvc mockMvc;

    @Value("${finance.backup.directory}")
    private Path backupDirectory;

    private FinanceApiClient finance;

    @BeforeEach
    void emptyBackupFolder() throws IOException {
        finance = new FinanceApiClient(mockMvc);
        for (Path backup : backups()) {
            Files.delete(backup);
        }
    }

    private List<Path> backups() throws IOException {
        if (Files.notExists(backupDirectory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(backupDirectory)) {
            return files.toList();
        }
    }

    private String read(String path) throws Exception {
        return finance.read(path).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private List<String> everything() throws Exception {
        return List.of(
                read("/accounts"),
                read("/kinds"),
                read("/operations"),
                read("/highlighted-kinds"),
                read("/assignments"),
                read("/limits"),
                read("/recurring-expenses"),
                read("/recurring-incomes"),
                read("/goals"),
                read("/expense-templates"));
    }

    private byte[] download() throws Exception {
        return finance.read("/backup").andReturn().getResponse().getContentAsByteArray();
    }

    private void fillFinance() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String trips = finance.kindNamed("Wycieczki");
        String deposit = finance.addAccount("Lokata", "DEPOSIT");
        finance.addOperation(finance.income("Wypłata", 500_000, FIRST));
        finance.addOperation(finance.transfer(100_000, FIRST, deposit));
        String shopping = finance.addOperation(
                finance.expense(CASH, finance.part(food, 2_000) + "," + finance.part(trips, 1_000)));
        finance.addOperation(finance.refund(shopping, FIRST, finance.part(trips, 400)));
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        finance.putJson("/recurring-expenses/" + UUID.randomUUID(), finance.recurringExpense("Klub", trips, tomorrow))
                .andExpect(status().isCreated());
        finance.putJson("/recurring-incomes/" + UUID.randomUUID(), finance.recurringIncome("Wypłata", tomorrow))
                .andExpect(status().isCreated());
        String flat = finance.addAccount("Mieszkanie", "SAVINGS");
        String salary = finance.recurringIncome("Pensja", tomorrow);
        String steps = ",\"steps\":[{\"type\":\"TRANSFER\",\"amount\":200000,\"accountId\":\"" + flat
                + "\"},{\"type\":\"ASSIGNMENT\",\"amount\":100000,\"purpose\":\"WANT\"}]}";
        finance.putJson("/recurring-incomes/" + UUID.randomUUID(), salary.substring(0, salary.length() - 1) + steps)
                .andExpect(status().isCreated());
        finance.putJson("/expense-templates/" + UUID.randomUUID(), finance.expenseTemplate("Kebab", food))
                .andExpect(status().isCreated());
        finance.putJson("/expense-templates/" + UUID.randomUUID(), finance.expenseTemplate("Obiad", food))
                .andExpect(status().isCreated());
        String goal = "/goals/" + UUID.randomUUID();
        finance.putJson(goal, finance.goal("Auto", 2_000_000)).andExpect(status().isCreated());
        finance.putJson(goal + "/entries/" + UUID.randomUUID(), "{\"amount\":700,\"date\":\"2026-12-09\"}")
                .andExpect(status().isCreated());
        finance.addAssignment(finance.assignment(FIRST, "MUST", 40_000));
        finance.addAssignment(finance.assignment(CASH, "WANT", 700));
        finance.patchJson("/accounts/" + deposit, "{\"archived\":true}");
        finance.patchJson("/kinds/" + trips, "{\"archived\":true,\"purpose\":\"MUST\"}");
        finance.putJson("/accounts/order", "{\"accountIds\":[\"" + CASH + "\",\"" + deposit + "\",\"" + FIRST + "\"]}");
        finance.putJson("/highlighted-kinds", "{\"mode\":\"EXCEPT\",\"kindIds\":[\"" + food + "\"]}");
        finance.putJson("/limits", finance.limits(100_000L, trips, 30_000)).andExpect(status().isNoContent());
    }

    @Test
    void downloadsOneFileNamedAfterItsTime() throws Exception {
        finance.read("/backup")
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(header().string("Content-Disposition", containsString("attachment; filename=\"finance-")))
                .andExpect(jsonPath("$.formatVersion").value(1))
                .andExpect(jsonPath("$.accounts", hasSize(2)))
                .andExpect(jsonPath("$.operations", hasSize(0)));
    }

    @Test
    void bringsEverythingBackAfterItWasChangedAndRemoved() throws Exception {
        fillFinance();
        List<String> before = everything();
        byte[] backup = download();

        String added = finance.addAccount("Nowe", "SAVINGS");
        finance.addOperation(finance.income("Po kopii", 100, added));
        finance.patchJson("/accounts/" + FIRST, "{\"name\":\"Zmienione\"}").andExpect(status().isOk());
        finance.putJson("/highlighted-kinds", "{\"mode\":\"BIGGEST\",\"kindIds\":[]}");
        finance.putJson("/limits", "{}").andExpect(status().isNoContent());
        finance.restore(backup).andExpect(status().isNoContent());

        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void bringsDebtsBackWithTheirSettlementsAlsoWhenTheLoanWasWrittenLater() throws Exception {
        String fun = finance.kindNamed("Rozrywka");
        String first = finance.addOperation(finance.income("Zwrot za bilet", 5_000, FIRST));
        String loan = finance.addOperation(finance.lent(30_000, "Paulina", CASH));
        finance.putJson("/operations/" + first, finance.returned(5_000, loan, FIRST))
                .andExpect(status().isOk());
        finance.addOperation(finance.debtExpense(loan, CASH, finance.part(fun, 25_000)));
        List<String> before = everything();
        byte[] backup = download();

        finance.remove("/operations/" + loan).andExpect(status().isNoContent());
        finance.restore(backup).andExpect(status().isNoContent());
        finance.restore(backup).andExpect(status().isNoContent());

        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void bringsThingsBoughtForMeBackWithTheirRepayments() throws Exception {
        String gifts = finance.kindNamed("Prezenty");
        String parts = finance.namedPart(gifts, "Portfel", 6_000) + "," + finance.namedPart(gifts, "Kawa", 6_000);
        String bought = finance.addOperation(finance.boughtForMe("Paulina", parts));
        finance.addOperation(finance.paidBack(10_000, bought, CASH));
        finance.addOperation(finance.paidBack(2_000, bought, FIRST));
        List<String> before = everything();
        byte[] backup = download();

        finance.remove("/operations/" + bought).andExpect(status().isNoContent());
        finance.restore(backup).andExpect(status().isNoContent());

        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void loadsABackupMadeBeforeAssignments() throws Exception {
        finance.addOperation(finance.income("Wypłata", 500_000, FIRST));
        String backup = new String(download(), StandardCharsets.UTF_8);
        String older = backup.replaceFirst(",\\s*\"assignments\" : \\[ ]", "");
        assertThat(older).isNotEqualTo(backup);
        finance.addAssignment(finance.assignment(FIRST, "MUST", 40_000));

        finance.restore(older.getBytes(StandardCharsets.UTF_8)).andExpect(status().isNoContent());

        finance.read("/operations").andExpect(jsonPath("$", hasSize(1)));
        finance.read("/assignments").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void loadsABackupMadeBeforeRecurringExpensesAndGoals() throws Exception {
        String backup = new String(download(), StandardCharsets.UTF_8);
        String older = backup.replaceFirst("(?s),\\s*\"recurringExpenses\" : \\[ ],\\s*\"goals\" : \\[ ]", "");
        assertThat(older).isNotEqualTo(backup);
        fillFinance();

        finance.restore(older.getBytes(StandardCharsets.UTF_8)).andExpect(status().isNoContent());

        finance.read("/recurring-expenses").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/goals").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void loadsABackupMadeBeforeRecurringIncomes() throws Exception {
        String backup = new String(download(), StandardCharsets.UTF_8);
        String older = backup.replaceFirst("(?s),\\s*\"recurringIncomes\" : \\[ ]", "");
        assertThat(older).isNotEqualTo(backup);
        fillFinance();

        finance.restore(older.getBytes(StandardCharsets.UTF_8)).andExpect(status().isNoContent());

        finance.read("/recurring-incomes").andExpect(jsonPath("$", hasSize(0)));
        finance.read("/recurring-expenses").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void loadsABackupMadeBeforeExpenseTemplates() throws Exception {
        String backup = new String(download(), StandardCharsets.UTF_8);
        String older = backup.replaceFirst("(?s),\\s*\"expenseTemplates\" : \\[ ]", "");
        assertThat(older).isNotEqualTo(backup);
        fillFinance();

        finance.restore(older.getBytes(StandardCharsets.UTF_8)).andExpect(status().isNoContent());

        finance.read("/expense-templates").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void refusesABackupWithATemplateOfAnUnknownKind() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        finance.putJson("/expense-templates/" + UUID.randomUUID(), finance.expenseTemplate("Kebab", food))
                .andExpect(status().isCreated());
        String backup = new String(download(), StandardCharsets.UTF_8);
        int templates = backup.indexOf("\"expenseTemplates\"");
        String damaged = backup.substring(0, templates)
                + backup.substring(templates).replace(food, UUID.randomUUID().toString());

        finance.restore(damaged.getBytes(StandardCharsets.UTF_8)).andExpect(status().isUnprocessableContent());

        finance.read("/expense-templates").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void loadsABackupMadeBeforeLimits() throws Exception {
        String backup = new String(download(), StandardCharsets.UTF_8);
        String older = backup.replaceFirst("(?s),\\s*\"monthlyLimits\" : \\{.*?}", "");
        assertThat(older).isNotEqualTo(backup);
        String food = finance.kindNamed("Jedzenie");
        finance.putJson("/limits", finance.limits(100_000L, food, 30_000)).andExpect(status().isNoContent());

        finance.restore(older.getBytes(StandardCharsets.UTF_8)).andExpect(status().isNoContent());

        finance.read("/limits").andExpect(jsonPath("$.want").isEmpty()).andExpect(jsonPath("$.kinds", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "\"amount\" : 30000|\"amount\" : 20000",
                "\"person\" : \"Paulina\"|\"person\" : null",
                "\"type\" : \"LENT\"|\"type\" : \"BORROWED\""
            })
    void refusesABackupWithADebtThatDoesNotAddUp(String damage) throws Exception {
        String loan = finance.addOperation(finance.lent(30_000, "Paulina", CASH));
        finance.addOperation(finance.returned(25_000, loan, FIRST));
        List<String> before = everything();
        String[] change = damage.split("\\|");
        String backup = new String(download(), StandardCharsets.UTF_8);
        String damaged = backup.replace(change[0], change[1]);
        assertThat(damaged).isNotEqualTo(backup);

        finance.restore(damaged.getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.backup.format"));

        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void restoresTheSameBackupTwice() throws Exception {
        fillFinance();
        List<String> before = everything();
        byte[] backup = download();

        finance.restore(backup).andExpect(status().isNoContent());
        finance.restore(backup).andExpect(status().isNoContent());

        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void acceptsNewOperationsAfterRestoringAndShowsThemFirst() throws Exception {
        fillFinance();
        byte[] backup = download();

        finance.restore(backup);
        finance.addOperation(finance.income("Najnowsza", 100, FIRST));

        finance.read("/operations")
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].title").value("Najnowsza"));
    }

    @Test
    void keepsTheCurrentStateInTheBackupFolderBeforeReplacingIt() throws Exception {
        byte[] empty = download();
        finance.addOperation(finance.income("Tylko tutaj", 100, FIRST));

        finance.restore(empty).andExpect(status().isNoContent());

        assertThat(backups()).hasSize(1);
        byte[] kept = Files.readAllBytes(backups().getFirst());
        finance.restore(kept).andExpect(status().isNoContent());
        finance.read("/operations").andExpect(jsonPath("$[*].title", contains("Tylko tutaj")));
    }

    @Test
    void tellsWhatTheFileContainsWithoutChangingAnything() throws Exception {
        fillFinance();
        byte[] backup = download();
        finance.addOperation(finance.income("Po kopii", 100, FIRST));

        finance.inspect(backup)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operations").value(4))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        finance.read("/operations").andExpect(jsonPath("$[*].title", hasItem("Po kopii")));
        assertThat(backups()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "not a backup",
                "null",
                "[]",
                "{}",
                "{\"formatVersion\":1}",
                "{\"formatVersion\":2,\"createdAt\":\"2026-12-11T10:00:00Z\"}"
            })
    void refusesAFileThatIsNotABackupAndChangesNothing(String file) throws Exception {
        fillFinance();
        List<String> before = everything();
        byte[] content = file.getBytes(StandardCharsets.UTF_8);

        finance.inspect(content)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.backup.format"));
        finance.restore(content)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.backup.format"));

        assertThat(everything()).isEqualTo(before);
        assertThat(backups()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "\"type\" : \"CASH\"|\"type\" : \"SAVINGS\"",
                "\"type\" : \"CASH\"|\"type\" : \"UNKNOWN\"",
                "\"amount\" : 2000|\"amount\" : -2000",
                "\"name\" : \"Lokata\"|\"name\" : \"KONTO\"",
                "\"name\" : \"Dom\"|\"name\" : \"ubiór\"",
                "\"mode\" : \"EXCEPT\"|\"mode\" : null",
                "\"want\" : 100000|\"want\" : 0",
                "\"amount\" : 400|\"amount\" : 4000",
                "\"dayOfMonth\" : |\"dayOfMonth\" : 9",
                "\"target\" : 2000000|\"target\" : 0"
            })
    void refusesADamagedBackupAndChangesNothing(String damage) throws Exception {
        fillFinance();
        List<String> before = everything();
        String[] change = damage.split("\\|");
        String backup = new String(download(), StandardCharsets.UTF_8);
        String damaged = backup.replace(change[0], change[1]);
        assertThat(damaged).isNotEqualTo(backup);

        finance.restore(damaged.getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.backup.format"));

        assertThat(everything()).isEqualTo(before);
    }

    @Test
    void refusesAnOperationOfAnAccountMissingInTheBackup() throws Exception {
        String lost = finance.addAccount("Zgubione", "SAVINGS");
        finance.addOperation(finance.income("Wypłata", 100, lost));
        String backup = new String(download(), StandardCharsets.UTF_8);
        String damaged = backup.replace(
                "\"toAccountId\" : \"" + lost, "\"toAccountId\" : \"11111111-1111-4111-8111-111111111111");
        assertThat(damaged).isNotEqualTo(backup);

        finance.restore(damaged.getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.backup.format"));
    }
}
