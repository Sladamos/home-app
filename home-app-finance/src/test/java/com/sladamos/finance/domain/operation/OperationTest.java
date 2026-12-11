package com.sladamos.finance.domain.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpensePurpose;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OperationTest {

    private static final LocalDate DECEMBER_9 = LocalDate.of(2026, 12, 9);

    private final AccountId millennium = new AccountId(UUID.randomUUID());
    private final AccountId cash = new AccountId(UUID.randomUUID());
    private final ExpenseKindId food = new ExpenseKindId(UUID.randomUUID());

    private ExpensePart part(long cents) {
        return new ExpensePart(food, ExpensePurpose.MUST, null, new MoneyAmount(cents));
    }

    private Expense expense(List<ExpensePart> parts) {
        return new Expense(millennium, new Purchase(" Kaufland ", Set.of(), parts));
    }

    private Operation operationTitled(String title, MoneyFlow flow) {
        OperationNote note = new OperationNote(DECEMBER_9, title, null);
        return new Operation(new OperationId(UUID.randomUUID()), note, flow);
    }

    @Test
    void countsAnExpenseAsTheSumOfItsParts() {
        Expense kaufland = expense(List.of(part(2000), part(1000)));

        assertThat(kaufland.amount()).isEqualTo(new MoneyAmount(3000));
        assertThat(kaufland.from()).contains(millennium);
        assertThat(kaufland.to()).isEmpty();
        assertThat(kaufland.purchase().orElseThrow().shop()).isEqualTo("Kaufland");
    }

    @Test
    void refusesAnExpenseWithoutParts() {
        assertThatThrownBy(() -> expense(List.of()))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.parts");
        assertThatThrownBy(() -> expense(null)).isInstanceOf(InvalidFinanceValueException.class);
    }

    @Test
    void refusesAnExpenseWhosePartsAddUpToTooMuch() {
        List<ExpensePart> tooMuch = List.of(part(MoneyAmount.MAX_CENTS), part(1));

        assertThatThrownBy(() -> expense(tooMuch))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.amount");
    }

    @Test
    void refusesATransferToTheSameAccount() {
        assertThatThrownBy(() -> new AccountRoute(cash, cash))
                .isInstanceOf(FinanceRuleViolationException.class)
                .hasMessage("finance.operation.sameAccount");
    }

    @Test
    void needsATitleForIncomeAndExpenseButNotForATransfer() {
        MoneyAmount amount = new MoneyAmount(100);
        IncomeOrigin salary = new IncomeOrigin(IncomeSource.SALARY, null);
        Income income = new Income(millennium, amount, salary);
        Transfer transfer = new Transfer(new AccountRoute(millennium, cash), amount);

        assertThat(operationTitled(" ", transfer).note().title()).isEmpty();
        assertThatThrownBy(() -> operationTitled(" ", income))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.title");
        assertThatThrownBy(() -> operationTitled(null, expense(List.of(part(1)))))
                .isInstanceOf(InvalidFinanceValueException.class);
    }

    @Test
    void treatsAnIncomeWithoutPurposeAsUnknown() {
        assertThat(new IncomeOrigin(IncomeSource.SALARY, null).purpose()).isEqualTo(IncomePurpose.UNKNOWN);
        assertThat(new IncomeOrigin(null, IncomePurpose.MUST).source()).isEqualTo(IncomeSource.OTHER);
    }

    @Test
    void needsADateAndTextsOfSensibleLength() {
        String tooLong = "a".repeat(OperationNote.MAX_DESCRIPTION_LENGTH + 1);

        assertThatThrownBy(() -> new OperationNote(null, "Zakupy", ""))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.date");
        assertThatThrownBy(() -> new OperationNote(DECEMBER_9, "Zakupy", tooLong))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.text");
    }
}
