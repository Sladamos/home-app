package com.sladamos.finance.application.template;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.template.ExpenseTemplate;
import com.sladamos.finance.domain.template.ExpenseTemplateDetails;
import com.sladamos.finance.domain.template.ExpenseTemplateId;
import com.sladamos.finance.domain.template.ExpenseTemplateRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceExpenseTemplateService {

    private final ExpenseTemplateRepository expenseTemplateRepository;
    private final AccountRepository accountRepository;
    private final ExpenseKindRepository expenseKindRepository;

    public FinanceExpenseTemplateService(
            ExpenseTemplateRepository expenseTemplateRepository,
            AccountRepository accountRepository,
            ExpenseKindRepository expenseKindRepository) {
        this.expenseTemplateRepository = expenseTemplateRepository;
        this.accountRepository = accountRepository;
        this.expenseKindRepository = expenseKindRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseTemplateView> all() {
        return expenseTemplateRepository.all().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutExpenseTemplateCommand command) {
        ExpenseTemplateDetails details = command.details();
        ensureKnown(details);
        Optional<ExpenseTemplate> existing = expenseTemplateRepository.findById(command.id());
        ExpenseTemplate template = new ExpenseTemplate(command.id(), details);
        expenseTemplateRepository.save(template);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void remove(ExpenseTemplateId id) {
        expenseTemplateRepository.remove(id);
    }

    private void ensureKnown(ExpenseTemplateDetails details) {
        if (accountRepository.findById(details.accountId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownAccount");
        }
        if (expenseKindRepository.findById(details.part().kindId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
    }

    private ExpenseTemplateView viewOf(ExpenseTemplate template) {
        ExpenseTemplateDetails details = template.details();
        ExpensePart part = details.part();
        return new ExpenseTemplateView(
                template.id().value(),
                details.title(),
                details.shop(),
                part.amount().cents(),
                details.accountId().value(),
                part.kindId().value(),
                part.purpose());
    }
}
