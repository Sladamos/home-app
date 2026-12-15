package com.sladamos.finance.domain.contents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountType;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.PurposeShare;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.kind.HighlightMode;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.operation.Expense;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Purchase;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FinanceContentsTest {

    private final Account cash = account("Gotówka", AccountType.CASH);
    private final Account bank = account("Konto", AccountType.CURRENT);
    private final ExpenseKind food = kind("Jedzenie");
    private final ExpenseKind trips = kind("Wycieczki");
    private final HighlightedKinds biggest = new HighlightedKinds(HighlightMode.BIGGEST, Set.of());
    private final MonthlyLimits withoutLimits = new MonthlyLimits(Optional.empty(), List.of());
    private final FinancePlans noPlans = new FinancePlans(List.of(), List.of(), List.of(), List.of());
    private final FinanceSettings plain = new FinanceSettings(biggest, withoutLimits, noPlans);

    private Account account(String name, AccountType type) {
        AccountDetails details = new AccountDetails(new FinanceName(name), new FinanceIcon("bank"), type);
        return new Account(new AccountId(UUID.randomUUID()), details, false);
    }

    private ExpenseKind kind(String name) {
        ExpenseKindDetails details =
                new ExpenseKindDetails(new FinanceName(name), new FinanceIcon("food"), ExpensePurpose.MUST);
        return new ExpenseKind(new ExpenseKindId(UUID.randomUUID()), details, false);
    }

    private Operation expense(Account account, ExpenseKind kind) {
        ExpensePart part = new ExpensePart(kind.id(), ExpensePurpose.MUST, "", new MoneyAmount(100));
        Purchase purchase = new Purchase("", Set.of(), List.of(part));
        OperationNote note = new OperationNote(LocalDate.of(2026, 12, 11), "Zakupy", "");
        return new Operation(new OperationId(UUID.randomUUID()), note, new Expense(account.id(), purchase));
    }

    private void assertRefused(Runnable creation) {
        assertThatThrownBy(creation::run)
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.backup.format");
    }

    @Test
    void keepsAccountsKindsAndOperationsThatFitTogether() {
        Operation operation = expense(bank, food);

        FinanceContents contents =
                new FinanceContents(List.of(bank, cash), List.of(food, trips), plain, List.of(operation), List.of());

        assertThat(contents.operations()).containsExactly(operation);
    }

    @Test
    void needsExactlyOneCashPlace() {
        Account secondCash = account("Portfel", AccountType.CASH);

        assertRefused(() -> new FinanceContents(List.of(bank), List.of(), plain, List.of(), List.of()));
        assertRefused(() -> new FinanceContents(List.of(cash, secondCash), List.of(), plain, List.of(), List.of()));
    }

    @Test
    void refusesRepeatedNamesOfAnySize() {
        assertRefused(() -> new FinanceContents(
                List.of(cash, bank, account("KONTO", AccountType.SAVINGS)), List.of(), plain, List.of(), List.of()));
        assertRefused(
                () -> new FinanceContents(List.of(cash), List.of(food, kind("jedzenie")), plain, List.of(), List.of()));
    }

    @Test
    void refusesRepeatedIds() {
        Operation operation = expense(bank, food);
        Account renamedBank =
                new Account(bank.id(), account("Inne", AccountType.SAVINGS).details(), false);
        ExpenseKind renamedFood = new ExpenseKind(food.id(), trips.details(), false);

        assertRefused(() -> new FinanceContents(
                List.of(cash, bank), List.of(food), plain, List.of(operation, operation), List.of()));
        assertRefused(
                () -> new FinanceContents(List.of(cash, bank, renamedBank), List.of(), plain, List.of(), List.of()));
        assertRefused(
                () -> new FinanceContents(List.of(cash), List.of(food, renamedFood), plain, List.of(), List.of()));
    }

    @Test
    void refusesOperationsOfUnknownAccountsAndKinds() {
        Operation operation = expense(bank, food);

        assertRefused(() -> new FinanceContents(List.of(cash), List.of(food), plain, List.of(operation), List.of()));
        assertRefused(
                () -> new FinanceContents(List.of(cash, bank), List.of(trips), plain, List.of(operation), List.of()));
    }

    @Test
    void refusesAnUnknownHighlightedKind() {
        HighlightedKinds highlighted = new HighlightedKinds(HighlightMode.CHOSEN, Set.of(food.id()));

        FinanceSettings settings = new FinanceSettings(highlighted, withoutLimits, noPlans);

        assertRefused(() -> new FinanceContents(List.of(cash), List.of(trips), settings, List.of(), List.of()));
    }

    @Test
    void refusesALimitOfAnUnknownKind() {
        KindLimit limit = new KindLimit(food.id(), new MoneyAmount(100));
        MonthlyLimits limits = new MonthlyLimits(Optional.empty(), List.of(limit));
        FinanceSettings settings = new FinanceSettings(biggest, limits, noPlans);

        assertRefused(() -> new FinanceContents(List.of(cash), List.of(trips), settings, List.of(), List.of()));
    }

    @Test
    void refusesAssignmentsOfUnknownAccountsAndRepeatedOnes() {
        PurposeShare share = new PurposeShare(ExpensePurpose.MUST, new MoneyAmount(100));
        AssignmentId id = new AssignmentId(UUID.randomUUID());
        Assignment assignment = new Assignment(id, bank.id(), share, LocalDate.of(2026, 12, 11));

        assertRefused(() -> new FinanceContents(List.of(cash), List.of(), plain, List.of(), List.of(assignment)));
        assertRefused(() ->
                new FinanceContents(List.of(cash, bank), List.of(), plain, List.of(), List.of(assignment, assignment)));
    }
}
