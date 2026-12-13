package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import java.util.List;
import java.util.Optional;

public interface OperationRepository {

    List<Operation> newestFirst();

    Optional<Operation> findById(OperationId id);

    Operation get(OperationId id);

    List<Operation> settlementsOf(OperationId debtId);

    List<Operation> refundsOf(OperationId expenseId);

    void save(Operation operation);

    void remove(OperationId id);

    boolean usesAccount(AccountId id);

    boolean usesKind(ExpenseKindId id);
}
