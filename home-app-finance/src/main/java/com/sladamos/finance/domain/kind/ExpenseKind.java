package com.sladamos.finance.domain.kind;

public record ExpenseKind(ExpenseKindId id, ExpenseKindDetails details, boolean archived) {

    public ExpenseKind withDetails(ExpenseKindDetails newDetails) {
        return new ExpenseKind(id, newDetails, archived);
    }

    public ExpenseKind withArchived(boolean nowArchived) {
        return new ExpenseKind(id, details, nowArchived);
    }
}
