package com.sladamos.finance.application.limit;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.limit.MonthlyLimitsRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceLimitService {

    private final MonthlyLimitsRepository monthlyLimitsRepository;
    private final ExpenseKindRepository expenseKindRepository;

    public FinanceLimitService(
            MonthlyLimitsRepository monthlyLimitsRepository, ExpenseKindRepository expenseKindRepository) {
        this.monthlyLimitsRepository = monthlyLimitsRepository;
        this.expenseKindRepository = expenseKindRepository;
    }

    @Transactional(readOnly = true)
    public MonthlyLimitsView current() {
        MonthlyLimits limits = monthlyLimitsRepository.current();
        List<KindLimitView> kinds = limits.kinds().stream().map(this::viewOf).toList();
        Long want = limits.want().map(MoneyAmount::cents).orElse(null);
        return new MonthlyLimitsView(want, kinds);
    }

    public void put(PutMonthlyLimitsCommand command) {
        MonthlyLimits limits = command.monthlyLimits();
        boolean allKnown = limits.kinds().stream()
                .map(KindLimit::kindId)
                .allMatch(id -> expenseKindRepository.findById(id).isPresent());
        if (!allKnown) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
        monthlyLimitsRepository.save(limits);
    }

    private KindLimitView viewOf(KindLimit limit) {
        return new KindLimitView(limit.kindId().value(), limit.amount().cents());
    }
}
