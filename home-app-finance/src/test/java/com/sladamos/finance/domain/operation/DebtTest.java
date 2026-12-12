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

class DebtTest {

    private static final LocalDate NOVEMBER_8 = LocalDate.of(2026, 11, 8);
    private static final LocalDate DECEMBER_3 = LocalDate.of(2026, 12, 3);

    private final AccountId cash = new AccountId(UUID.randomUUID());
    private final AccountId bank = new AccountId(UUID.randomUUID());
    private final DebtTerms paulina = new DebtTerms(" Paulina ", null);
    private final Operation lent = operation(NOVEMBER_8, new Lent(cash, new MoneyAmount(30000), paulina));
    private final Operation borrowed = operation(NOVEMBER_8, new Borrowed(bank, new MoneyAmount(15000), paulina));

    private Operation operation(LocalDate date, MoneyFlow flow) {
        OperationNote note = new OperationNote(date, "", "");
        return new Operation(new OperationId(UUID.randomUUID()), note, flow);
    }

    private Operation returned(LocalDate date, long cents) {
        return operation(date, new Returned(bank, new MoneyAmount(cents), lent.id()));
    }

    private Operation paidBack(LocalDate date, long cents) {
        return operation(date, new PaidBack(bank, new MoneyAmount(cents), borrowed.id()));
    }

    private MoneyFlow spent(Operation debt, AccountId account, long cents) {
        ExpenseKindId food = new ExpenseKindId(UUID.randomUUID());
        ExpensePart pizza = new ExpensePart(food, ExpensePurpose.WANT, "pizza", new MoneyAmount(cents));
        return new DebtExpense(account, new Purchase("", Set.of(), List.of(pizza)), debt.id());
    }

    private void assertRefused(String messageKey, Operation loan, Operation... settlements) {
        assertThatThrownBy(() -> new Debt(loan, List.of(settlements)))
                .isInstanceOf(FinanceRuleViolationException.class)
                .hasMessage(messageKey);
    }

    @Test
    void isSettledWithMoneyAndWithTheRestTurnedIntoAnExpense() {
        Operation pizza = operation(NOVEMBER_8, spent(lent, cash, 10000));

        Debt debt = new Debt(lent, List.of(returned(DECEMBER_3, 20000), pizza));

        assertThat(debt.settlements()).hasSize(2);
        assertThat(paulina.person()).isEqualTo("Paulina");
    }

    @Test
    void isPaidBackWithMoneyAndWithAnExpenseFromAnyAccountOnAnyLaterDay() {
        Operation pizza = operation(DECEMBER_3, spent(borrowed, cash, 5000));

        assertThat(new Debt(borrowed, List.of(paidBack(NOVEMBER_8, 10000), pizza)).settlements())
                .hasSize(2);
    }

    @Test
    void isNeverSettledAboveItsAmount() {
        assertRefused("finance.debt.tooMuch", lent, returned(DECEMBER_3, 20000), returned(DECEMBER_3, 10001));
        assertRefused("finance.debt.tooMuch", borrowed, paidBack(DECEMBER_3, 15001));
    }

    @Test
    void isNotSettledBeforeItWasMade() {
        assertRefused("finance.debt.tooEarly", lent, returned(NOVEMBER_8.minusDays(1), 100));
    }

    @Test
    void isSettledOnlyInItsOwnDirection() {
        assertRefused("finance.debt.direction", lent, paidBack(DECEMBER_3, 100));
        assertRefused("finance.debt.direction", borrowed, returned(DECEMBER_3, 100));
    }

    @Test
    void keepsTheDayAndTheAccountWhenLentMoneyTurnsIntoAnExpense() {
        Operation otherDay = operation(DECEMBER_3, spent(lent, cash, 100));
        Operation otherAccount = operation(NOVEMBER_8, spent(lent, bank, 100));

        assertRefused("finance.debt.conversion", lent, otherDay);
        assertRefused("finance.debt.conversion", lent, otherAccount);
    }

    @Test
    void movesTheExpensesMadeOfLentMoneyTogetherWithTheLoan() {
        Operation pizza = operation(NOVEMBER_8, spent(lent, cash, 10000));
        Operation money = returned(DECEMBER_3, 100);
        OperationNote later = new OperationNote(NOVEMBER_8.plusDays(2), "", "");
        Operation moved = new Operation(lent.id(), later, new Lent(bank, new MoneyAmount(30000), paulina));

        Debt debt = new ChangedLoan(moved, List.of(pizza, money)).debt();

        Operation movedPizza = debt.settlements().getFirst();
        assertThat(movedPizza.id()).isEqualTo(pizza.id());
        assertThat(movedPizza.note().date()).isEqualTo(NOVEMBER_8.plusDays(2));
        assertThat(movedPizza.flow().from()).contains(bank);
        assertThat(movedPizza.flow().amount()).isEqualTo(new MoneyAmount(10000));
        assertThat(debt.settlements().getLast()).isEqualTo(money);
    }

    @Test
    void leavesTheExpensesThatPaidBackABorrowedLoanWhereTheyWere() {
        Operation pizza = operation(DECEMBER_3, spent(borrowed, cash, 5000));
        OperationNote later = new OperationNote(NOVEMBER_8.plusDays(2), "", "");
        Operation moved = new Operation(borrowed.id(), later, borrowed.flow());

        assertThat(new ChangedLoan(moved, List.of(pizza)).debt().settlements()).containsExactly(pizza);
    }

    @Test
    void isMadeOnlyOfALoan() {
        Operation transfer = operation(NOVEMBER_8, new Transfer(new AccountRoute(cash, bank), new MoneyAmount(100)));
        Operation itself =
                new Operation(lent.id(), lent.note(), returned(NOVEMBER_8, 1).flow());

        assertRefused("finance.debt.unknown", transfer);
        assertRefused("finance.debt.unknown", itself, itself);
    }

    @Test
    void isDueAtTheEarliestOnTheDayItWasMade() {
        MoneyAmount amount = new MoneyAmount(100);
        DebtTerms sameDay = new DebtTerms("Tomek", NOVEMBER_8);
        DebtTerms dayBefore = new DebtTerms("Tomek", NOVEMBER_8.minusDays(1));

        assertThat(new Debt(operation(NOVEMBER_8, new Lent(cash, amount, sameDay)), List.of()).settlements())
                .isEmpty();
        assertRefused("finance.debt.due", operation(NOVEMBER_8, new Borrowed(cash, amount, dayBefore)));
    }

    @Test
    void needsAPersonWithANameOfSensibleLength() {
        String tooLong = "a".repeat(DebtTerms.MAX_PERSON_LENGTH + 1);

        for (String person : new String[] {null, "", "  ", tooLong}) {
            assertThatThrownBy(() -> new DebtTerms(person, null))
                    .isInstanceOf(InvalidFinanceValueException.class)
                    .hasMessage("finance.validation.person");
        }
    }
}
