package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutKindLimitRequest;
import com.sladamos.finance.api.request.PutMonthlyLimitsRequest;
import com.sladamos.finance.application.limit.PutMonthlyLimitsCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class FinanceLimitRequestMapper {

    public PutMonthlyLimitsCommand putMonthlyLimitsCommand(PutMonthlyLimitsRequest request) {
        List<PutKindLimitRequest> sent = request.kinds() == null ? List.of() : request.kinds();
        List<KindLimit> kinds = sent.stream().map(this::kindLimitOf).toList();
        Optional<MoneyAmount> want = Optional.ofNullable(request.want()).map(MoneyAmount::new);
        MonthlyLimits limits = new MonthlyLimits(want, kinds);
        return new PutMonthlyLimitsCommand(limits);
    }

    private KindLimit kindLimitOf(PutKindLimitRequest request) {
        ExpenseKindId kindId = new ExpenseKindId(request.kindId());
        MoneyAmount amount = request.amount() == null ? null : new MoneyAmount(request.amount());
        return new KindLimit(kindId, amount);
    }
}
