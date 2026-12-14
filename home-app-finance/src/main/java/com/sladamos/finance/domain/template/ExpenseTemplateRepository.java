package com.sladamos.finance.domain.template;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import java.util.List;
import java.util.Optional;

public interface ExpenseTemplateRepository {

    List<ExpenseTemplate> all();

    Optional<ExpenseTemplate> findById(ExpenseTemplateId id);

    void save(ExpenseTemplate template);

    void remove(ExpenseTemplateId id);

    boolean usesAccount(AccountId accountId);

    boolean usesKind(ExpenseKindId kindId);
}
