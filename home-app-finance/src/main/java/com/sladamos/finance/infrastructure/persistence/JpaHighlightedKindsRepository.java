package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.kind.HighlightedKindsRepository;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaHighlightedKindsRepository implements HighlightedKindsRepository {

    private final HighlightSettingJpaEntityRepository highlightSettingJpaEntityRepository;

    public JpaHighlightedKindsRepository(HighlightSettingJpaEntityRepository highlightSettingJpaEntityRepository) {
        this.highlightSettingJpaEntityRepository = highlightSettingJpaEntityRepository;
    }

    @Override
    public HighlightedKinds current() {
        HighlightSettingJpaEntity entity = setting();
        Set<ExpenseKindId> kindIds =
                entity.getKindIds().stream().map(ExpenseKindId::new).collect(Collectors.toSet());
        return new HighlightedKinds(entity.getMode(), kindIds);
    }

    @Override
    public void save(HighlightedKinds highlightedKinds) {
        HighlightSettingJpaEntity entity = setting();
        Set<UUID> kindIds =
                highlightedKinds.kindIds().stream().map(ExpenseKindId::value).collect(Collectors.toSet());
        entity.setMode(highlightedKinds.mode());
        entity.setKindIds(kindIds);
        highlightSettingJpaEntityRepository.saveAndFlush(entity);
    }

    private HighlightSettingJpaEntity setting() {
        return highlightSettingJpaEntityRepository
                .findById(HighlightSettingJpaEntity.ONLY_ID)
                .orElseGet(HighlightSettingJpaEntity::new);
    }
}
