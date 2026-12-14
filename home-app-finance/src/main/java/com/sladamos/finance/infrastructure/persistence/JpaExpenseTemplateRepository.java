package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.template.ExpenseTemplate;
import com.sladamos.finance.domain.template.ExpenseTemplateDetails;
import com.sladamos.finance.domain.template.ExpenseTemplateId;
import com.sladamos.finance.domain.template.ExpenseTemplateRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaExpenseTemplateRepository implements ExpenseTemplateRepository {

    private final ExpenseTemplateJpaEntityRepository expenseTemplateJpaEntityRepository;

    public JpaExpenseTemplateRepository(ExpenseTemplateJpaEntityRepository expenseTemplateJpaEntityRepository) {
        this.expenseTemplateJpaEntityRepository = expenseTemplateJpaEntityRepository;
    }

    @Override
    public List<ExpenseTemplate> all() {
        return expenseTemplateJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(this::templateOf)
                .toList();
    }

    @Override
    public Optional<ExpenseTemplate> findById(ExpenseTemplateId id) {
        return expenseTemplateJpaEntityRepository.findById(id.value()).map(this::templateOf);
    }

    @Override
    public void save(ExpenseTemplate template) {
        UUID id = template.id().value();
        ExpenseTemplateJpaEntity entity =
                expenseTemplateJpaEntityRepository.findById(id).orElseGet(() -> new ExpenseTemplateJpaEntity(id));
        ExpenseTemplateDetails details = template.details();
        ExpensePart part = details.part();
        entity.setTitle(details.title());
        entity.setShop(details.shop());
        entity.setAmount(part.amount().cents());
        entity.setAccountId(details.accountId().value());
        entity.setKindId(part.kindId().value());
        entity.setPurpose(part.purpose());
        expenseTemplateJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(ExpenseTemplateId id) {
        expenseTemplateJpaEntityRepository.deleteById(id.value());
    }

    @Override
    public boolean usesAccount(AccountId accountId) {
        return expenseTemplateJpaEntityRepository.existsByAccountId(accountId.value());
    }

    @Override
    public boolean usesKind(ExpenseKindId kindId) {
        return expenseTemplateJpaEntityRepository.existsByKindId(kindId.value());
    }

    private ExpenseTemplate templateOf(ExpenseTemplateJpaEntity entity) {
        ExpenseTemplateId id = new ExpenseTemplateId(entity.getId());
        AccountId accountId = new AccountId(entity.getAccountId());
        ExpenseKindId kindId = new ExpenseKindId(entity.getKindId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        ExpensePart part = new ExpensePart(kindId, entity.getPurpose(), "", amount);
        ExpenseTemplateDetails details =
                new ExpenseTemplateDetails(entity.getTitle(), entity.getShop(), accountId, part);
        return new ExpenseTemplate(id, details);
    }
}
