package com.sladamos.finance.domain.contents;

import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.operation.Debt;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.Purchase;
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
