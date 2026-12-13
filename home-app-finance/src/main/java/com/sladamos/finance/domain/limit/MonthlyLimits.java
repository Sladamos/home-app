package com.sladamos.finance.domain.limit;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record MonthlyLimits(Optional<MoneyAmount> want, List<KindLimit> kinds) {

    public MonthlyLimits {
        kinds = List.copyOf(kinds);
        Set<ExpenseKindId> limited = kinds.stream().map(KindLimit::kindId).collect(Collectors.toSet());
        if (limited.size() != kinds.size()) {
            throw new InvalidFinanceValueException("finance.validation.repeatedLimit");
        }
    }

    public MonthlyLimits without(ExpenseKindId removed) {
        List<KindLimit> kept =
                kinds.stream().filter(limit -> !limit.kindId().equals(removed)).toList();
        return new MonthlyLimits(want, kept);
    }
}
