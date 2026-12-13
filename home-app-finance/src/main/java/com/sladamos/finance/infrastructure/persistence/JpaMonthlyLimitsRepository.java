package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.limit.KindLimit;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.limit.MonthlyLimitsRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaMonthlyLimitsRepository implements MonthlyLimitsRepository {

    private final LimitSettingJpaEntityRepository limitSettingJpaEntityRepository;

    public JpaMonthlyLimitsRepository(LimitSettingJpaEntityRepository limitSettingJpaEntityRepository) {
        this.limitSettingJpaEntityRepository = limitSettingJpaEntityRepository;
    }

    @Override
    public MonthlyLimits current() {
        LimitSettingJpaEntity entity = setting();
        List<KindLimit> kinds = entity.getKindAmounts().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(this::kindLimitOf)
                .toList();
        Optional<MoneyAmount> want = Optional.ofNullable(entity.getWantAmount()).map(MoneyAmount::new);
        return new MonthlyLimits(want, kinds);
    }

    @Override
    public void save(MonthlyLimits monthlyLimits) {
        LimitSettingJpaEntity entity = setting();
        Map<UUID, Long> kindAmounts = monthlyLimits.kinds().stream()
                .collect(Collectors.toMap(
                        limit -> limit.kindId().value(), limit -> limit.amount().cents()));
        Long wantAmount = monthlyLimits.want().map(MoneyAmount::cents).orElse(null);
        entity.setWantAmount(wantAmount);
        entity.setKindAmounts(kindAmounts);
        limitSettingJpaEntityRepository.saveAndFlush(entity);
    }

    private KindLimit kindLimitOf(Map.Entry<UUID, Long> entry) {
        ExpenseKindId kindId = new ExpenseKindId(entry.getKey());
        MoneyAmount amount = new MoneyAmount(entry.getValue());
        return new KindLimit(kindId, amount);
    }

    private LimitSettingJpaEntity setting() {
        return limitSettingJpaEntityRepository
                .findById(LimitSettingJpaEntity.ONLY_ID)
                .orElseGet(LimitSettingJpaEntity::new);
    }
}
