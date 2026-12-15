package com.sladamos.finance.domain.contents;

import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.goal.Goal;
import com.sladamos.finance.domain.goal.GoalEntry;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.operation.Debt;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.Purchase;
import com.sladamos.finance.domain.operation.RefundedExpense;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.template.ExpenseTemplate;
import com.sladamos.finance.domain.template.ExpenseTemplateDetails;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record FinanceContents(
        List<Account> accounts,
        List<ExpenseKind> kinds,
        FinanceSettings settings,
        List<Operation> operations,
        List<Assignment> assignments) {

    public FinanceContents {
        accounts = List.copyOf(accounts);
        kinds = List.copyOf(kinds);
        operations = List.copyOf(operations);
        assignments = List.copyOf(assignments);
        ensureAccountsAreDistinct(accounts);
        ensureKindsAreDistinct(kinds);
        ensure(allDifferent(operations.stream().map(Operation::id)));
        Set<AccountId> accountIds = accounts.stream().map(Account::id).collect(Collectors.toSet());
        Set<ExpenseKindId> kindIds = kinds.stream().map(ExpenseKind::id).collect(Collectors.toSet());
        List<MoneyFlow> flows = operations.stream().map(Operation::flow).toList();
        ensure(flows.stream().flatMap(this::accountsOf).allMatch(accountIds::contains));
        ensure(flows.stream().flatMap(this::kindsOf).allMatch(kindIds::contains));
        ensure(kindIds.containsAll(settings.highlightedKinds().kindIds()));
        ensure(settings.monthlyLimits().kinds().stream().map(KindLimit::kindId).allMatch(kindIds::contains));
        ensureDebtsAddUp(operations);
        ensureRefundsAddUp(operations);
        ensurePlansFit(settings.plans());
        List<RecurringExpenseDetails> recurring = settings.plans().recurringExpenses().stream()
                .map(RecurringExpense::details)
                .toList();
        ensure(recurring.stream().map(RecurringExpenseDetails::accountId).allMatch(accountIds::contains));
        ensure(recurring.stream().map(details -> details.part().kindId()).allMatch(kindIds::contains));
        ensure(settings.plans().recurringIncomes().stream()
                .map(recurringIncome -> recurringIncome.details().accountId())
                .allMatch(accountIds::contains));
        List<ExpenseTemplateDetails> templates = settings.plans().expenseTemplates().stream()
                .map(ExpenseTemplate::details)
                .toList();
        ensure(templates.stream().map(ExpenseTemplateDetails::accountId).allMatch(accountIds::contains));
        ensure(templates.stream().map(details -> details.part().kindId()).allMatch(kindIds::contains));
        ensure(allDifferent(assignments.stream().map(Assignment::id)));
        ensure(assignments.stream().map(Assignment::accountId).allMatch(accountIds::contains));
    }

    private void ensureDebtsAddUp(List<Operation> checked) {
        Map<OperationId, List<Operation>> settlements = checked.stream()
                .filter(operation -> operation.flow().settledDebt().isPresent())
                .collect(Collectors.groupingBy(
                        operation -> operation.flow().settledDebt().orElseThrow()));
        List<Operation> loans = checked.stream()
                .filter(operation -> operation.flow().terms().isPresent())
                .toList();
        Set<OperationId> loanIds = loans.stream().map(Operation::id).collect(Collectors.toSet());
        ensure(loanIds.containsAll(settlements.keySet()));
        loans.forEach(loan -> new Debt(loan, settlements.getOrDefault(loan.id(), List.of())));
    }

    private void ensureRefundsAddUp(List<Operation> checked) {
        Map<OperationId, List<Operation>> refunds = checked.stream()
                .filter(operation -> operation.flow().refundedExpense().isPresent())
                .collect(Collectors.groupingBy(
                        operation -> operation.flow().refundedExpense().orElseThrow()));
        List<Operation> expenses = checked.stream()
                .filter(operation -> refunds.containsKey(operation.id()))
                .toList();
        ensure(expenses.size() == refunds.size());
        expenses.forEach(expense -> new RefundedExpense(expense, refunds.get(expense.id())));
    }

    private void ensurePlansFit(FinancePlans plans) {
        ensure(allDifferent(plans.recurringExpenses().stream().map(RecurringExpense::id)));
        ensure(allDifferent(plans.recurringIncomes().stream().map(RecurringIncome::id)));
        ensure(allDifferent(plans.goals().stream().map(Goal::id)));
        ensure(allDifferent(plans.expenseTemplates().stream().map(ExpenseTemplate::id)));
        ensure(plans.goals().stream()
                .allMatch(goal -> allDifferent(goal.entries().stream().map(GoalEntry::id))));
    }

    private void ensureAccountsAreDistinct(List<Account> checked) {
        ensure(checked.stream().filter(Account::isCash).count() == 1);
        ensure(allDifferent(checked.stream().map(Account::id)));
        ensure(allDifferent(
                checked.stream().map(account -> account.details().name().key())));
    }

    private void ensureKindsAreDistinct(List<ExpenseKind> checked) {
        ensure(allDifferent(checked.stream().map(ExpenseKind::id)));
        ensure(allDifferent(checked.stream().map(kind -> kind.details().name().key())));
    }

    private Stream<AccountId> accountsOf(MoneyFlow flow) {
        return Stream.concat(flow.from().stream(), flow.to().stream());
    }

    private Stream<ExpenseKindId> kindsOf(MoneyFlow flow) {
        return flow.purchase().stream()
                .map(Purchase::parts)
                .flatMap(List::stream)
                .map(ExpensePart::kindId);
    }

    private boolean allDifferent(Stream<?> values) {
        Set<Object> seen = new HashSet<>();
        return values.allMatch(seen::add);
    }

    private void ensure(boolean fitting) {
        if (!fitting) {
            throw new InvalidFinanceValueException("finance.backup.format");
        }
    }
}
