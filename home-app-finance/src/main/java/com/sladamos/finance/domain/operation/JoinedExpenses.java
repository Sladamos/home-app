package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public record JoinedExpenses(Operation kept, Operation joined) {

    public JoinedExpenses {
        if (kept.id().equals(joined.id())) {
            throw new FinanceRuleViolationException("finance.join.itself");
        }
        if (!isOrdinaryExpense(kept) || !isOrdinaryExpense(joined)) {
            throw new FinanceRuleViolationException("finance.join.onlyExpenses");
        }
        if (!kept.flow().from().equals(joined.flow().from())) {
            throw new FinanceRuleViolationException("finance.join.otherAccount");
        }
        if (!kept.note().date().equals(joined.note().date())) {
            throw new FinanceRuleViolationException("finance.join.otherDay");
        }
    }

    public Operation operation() {
        Purchase keptPurchase = kept.flow().purchase().orElseThrow();
        Purchase joinedPurchase = joined.flow().purchase().orElseThrow();
        String shop = keptPurchase.shop().isEmpty() ? joinedPurchase.shop() : keptPurchase.shop();
        Set<ExpenseMarker> markers = new TreeSet<>(keptPurchase.markers());
        markers.addAll(joinedPurchase.markers());
        List<ExpensePart> parts = partsOf(keptPurchase, joinedPurchase);
        AccountId account = kept.flow().from().orElseThrow();
        Expense expense = new Expense(account, new Purchase(shop, markers, parts));
        OperationNote keptNote = kept.note();
        String description = keptNote.description().isEmpty() ? joined.note().description() : keptNote.description();
        OperationNote note = new OperationNote(keptNote.date(), keptNote.title(), description);
        return new Operation(kept.id(), note, expense);
    }

    private List<ExpensePart> partsOf(Purchase keptPurchase, Purchase joinedPurchase) {
        List<ExpensePart> parts = new ArrayList<>();
        Stream.concat(keptPurchase.parts().stream(), joinedPurchase.parts().stream())
                .forEach(part -> addTo(parts, part));
        return parts;
    }

    private void addTo(List<ExpensePart> parts, ExpensePart part) {
        for (int place = 0; place < parts.size(); place++) {
            ExpensePart earlier = parts.get(place);
            if (isSameItem(earlier, part)) {
                long cents = earlier.amount().cents() + part.amount().cents();
                MoneyAmount amount = new MoneyAmount(cents);
                parts.set(place, new ExpensePart(earlier.kindId(), earlier.purpose(), earlier.name(), amount));
                return;
            }
        }
        parts.add(part);
    }

    private boolean isSameItem(ExpensePart first, ExpensePart second) {
        return first.kindId().equals(second.kindId())
                && first.purpose() == second.purpose()
                && first.name().equalsIgnoreCase(second.name());
    }

    private boolean isOrdinaryExpense(Operation operation) {
        MoneyFlow flow = operation.flow();
        return flow.type() == OperationType.EXPENSE && flow.settledDebt().isEmpty();
    }
}
