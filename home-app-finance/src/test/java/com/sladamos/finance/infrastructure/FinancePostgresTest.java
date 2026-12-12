package com.sladamos.finance.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.contents.FinanceContentsRepository;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.operation.DebtTerms;
import com.sladamos.finance.domain.operation.Expense;
import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Income;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.Lent;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.operation.Purchase;
import com.sladamos.finance.domain.operation.Returned;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(classes = HomeApp.class)
@Testcontainers
class FinancePostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ExpenseKindRepository expenseKindRepository;

    @Autowired
    private OperationRepository operationRepository;

    @Autowired
    private FinanceContentsRepository financeContentsRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void keepsAnExpenseOnPostgres() {
        Account account = accountRepository.all().getFirst();
        ExpenseKind kind = expenseKindRepository.all().getFirst();
        ExpensePart part = new ExpensePart(kind.id(), ExpensePurpose.MUST, "kurtka", new MoneyAmount(5000));
        Purchase purchase = new Purchase("Lidl", Set.of(ExpenseMarker.BIG), List.of(part));
        OperationNote note = new OperationNote(LocalDate.of(2026, 11, 21), "Zakupy", "opis");
        OperationId id = new OperationId(UUID.randomUUID());
        Operation saved = new Operation(id, note, new Expense(account.id(), purchase));

        operationRepository.save(saved);

        assertThat(operationRepository.findById(id)).contains(saved);
        operationRepository.remove(id);
        assertThat(operationRepository.findById(id)).isEmpty();
    }

    @Test
    void replacesEverythingOnPostgresAndKeepsTheOrderWithinADay() {
        FinanceContents empty = financeContentsRepository.current();
        AccountId account = empty.accounts().getFirst().id();
        for (String title : List.of("pierwsza", "druga", "trzecia")) {
            OperationNote note = new OperationNote(LocalDate.of(2026, 12, 1), title, "");
            Income income = new Income(account, new MoneyAmount(100), new IncomeOrigin(null, null));
            operationRepository.save(new Operation(new OperationId(UUID.randomUUID()), note, income));
        }
        FinanceContents filled = financeContentsRepository.current();

        financeContentsRepository.replace(empty);
        assertThat(financeContentsRepository.current()).isEqualTo(empty);
        financeContentsRepository.replace(filled);
        assertThat(financeContentsRepository.current()).isEqualTo(filled);

        financeContentsRepository.replace(empty);
    }

    @Test
    void replacesDebtsWithTheirSettlementsOnPostgres() {
        FinanceContents empty = financeContentsRepository.current();
        AccountId account = empty.accounts().getFirst().id();
        OperationNote note = new OperationNote(LocalDate.of(2026, 12, 1), "", "");
        MoneyAmount amount = new MoneyAmount(30000);
        OperationId loanId = new OperationId(UUID.randomUUID());
        DebtTerms terms = new DebtTerms("Paulina", LocalDate.of(2026, 12, 20));
        operationRepository.save(new Operation(loanId, note, new Lent(account, amount, terms)));
        Returned returned = new Returned(account, amount, loanId);
        operationRepository.save(new Operation(new OperationId(UUID.randomUUID()), note, returned));
        FinanceContents filled = financeContentsRepository.current();

        financeContentsRepository.replace(empty);
        financeContentsRepository.replace(filled);
        assertThat(financeContentsRepository.current()).isEqualTo(filled);

        financeContentsRepository.replace(empty);
        assertThat(financeContentsRepository.current()).isEqualTo(empty);
    }

    @Test
    void protectsEveryFinanceTableFromThePublicApiOfTheCloud() {
        List<String> unprotected = jdbcTemplate.queryForList(
                "SELECT tablename FROM pg_tables WHERE NOT rowsecurity"
                        + " AND (schemaname = 'finance' OR tablename = 'flyway_finance_history')",
                String.class);
        Integer tables = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_tables WHERE schemaname = 'finance'", Integer.class);

        assertThat(tables).isPositive();
        assertThat(unprotected).isEmpty();
    }
}
