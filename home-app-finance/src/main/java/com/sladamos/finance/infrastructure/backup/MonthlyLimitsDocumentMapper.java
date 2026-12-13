package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.KindLimitDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.MonthlyLimitsDocument;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class MonthlyLimitsDocumentMapper {

    public MonthlyLimitsDocument toDocument(MonthlyLimits limits) {
        Long want = limits.want().map(MoneyAmount::cents).orElse(null);
        List<KindLimitDocument> kinds =
                limits.kinds().stream().map(this::kindLimitDocument).toList();
        return new MonthlyLimitsDocument(want, kinds);
    }

    public MonthlyLimits toLimits(MonthlyLimitsDocument document) {
        Optional<MoneyAmount> want = Optional.ofNullable(document.want()).map(MoneyAmount::new);
        List<KindLimit> kinds = document.kinds().stream().map(this::kindLimitOf).toList();
        return new MonthlyLimits(want, kinds);
    }

    private KindLimitDocument kindLimitDocument(KindLimit limit) {
        return new KindLimitDocument(limit.kindId().value(), limit.amount().cents());
    }

    private KindLimit kindLimitOf(KindLimitDocument document) {
        ExpenseKindId kindId = new ExpenseKindId(document.kindId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        return new KindLimit(kindId, amount);
    }
}
