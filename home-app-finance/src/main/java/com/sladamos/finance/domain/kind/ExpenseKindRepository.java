package com.sladamos.finance.domain.kind;

import java.util.List;
import java.util.Optional;

public interface ExpenseKindRepository {

    List<ExpenseKind> all();

    Optional<ExpenseKind> findById(ExpenseKindId id);

    ExpenseKind get(ExpenseKindId id);

    void save(ExpenseKind kind);

    void remove(ExpenseKindId id);
}
