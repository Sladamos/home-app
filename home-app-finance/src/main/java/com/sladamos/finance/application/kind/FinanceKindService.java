package com.sladamos.finance.application.kind;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.kind.HighlightedKindsRepository;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.limit.MonthlyLimitsRepository;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import com.sladamos.finance.domain.template.ExpenseTemplateRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceKindService {

    private final ExpenseKindRepository expenseKindRepository;
    private final HighlightedKindsRepository highlightedKindsRepository;
    private final MonthlyLimitsRepository monthlyLimitsRepository;
    private final OperationRepository operationRepository;
    private final RecurringExpenseRepository recurringExpenseRepository;
    private final ExpenseTemplateRepository expenseTemplateRepository;

    public FinanceKindService(
            ExpenseKindRepository expenseKindRepository,
            HighlightedKindsRepository highlightedKindsRepository,
            MonthlyLimitsRepository monthlyLimitsRepository,
            OperationRepository operationRepository,
            RecurringExpenseRepository recurringExpenseRepository,
            ExpenseTemplateRepository expenseTemplateRepository) {
        this.expenseKindRepository = expenseKindRepository;
        this.highlightedKindsRepository = highlightedKindsRepository;
        this.monthlyLimitsRepository = monthlyLimitsRepository;
        this.operationRepository = operationRepository;
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.expenseTemplateRepository = expenseTemplateRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpenseKindView> all() {
        return expenseKindRepository.all().stream().map(this::viewOf).toList();
    }

    @Transactional(readOnly = true)
    public ExpenseKindView kind(ExpenseKindId id) {
        ExpenseKind kind = expenseKindRepository.get(id);
        return viewOf(kind);
    }

    @Transactional(readOnly = true)
    public HighlightedKindsView highlighted() {
        HighlightedKinds highlighted = highlightedKindsRepository.current();
        List<UUID> kindIds = highlighted.kindIds().stream()
                .map(ExpenseKindId::value)
                .sorted()
                .toList();
        return new HighlightedKindsView(highlighted.mode(), kindIds);
    }

    public PutOutcome put(PutExpenseKindCommand command) {
        Optional<ExpenseKind> existing = expenseKindRepository.findById(command.id());
        ExpenseKind kind = existing.map(known -> known.withDetails(command.details()))
                .orElseGet(() -> new ExpenseKind(command.id(), command.details(), false));
        save(kind);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void patch(PatchExpenseKindCommand command) {
        ExpenseKind kind = expenseKindRepository.get(command.id());
        ExpenseKindDetails current = kind.details();
        FinanceName name = command.name() == null ? current.name() : command.name();
        FinanceIcon icon = command.icon() == null ? current.icon() : command.icon();
        ExpensePurpose purpose = command.purpose() == null ? current.purpose() : command.purpose();
        boolean archived = command.archived() == null ? kind.archived() : command.archived();
        ExpenseKindDetails details = new ExpenseKindDetails(name, icon, purpose);
        ExpenseKind changed = kind.withDetails(details).withArchived(archived);
        save(changed);
    }

    public void highlight(HighlightKindsCommand command) {
        HighlightedKinds highlighted = command.highlightedKinds();
        boolean allKnown = highlighted.kindIds().stream()
                .allMatch(id -> expenseKindRepository.findById(id).isPresent());
        if (!allKnown) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
        highlightedKindsRepository.save(highlighted);
    }

    public void remove(ExpenseKindId id) {
        if (expenseKindRepository.findById(id).isEmpty()) {
            return;
        }
        boolean used = operationRepository.usesKind(id)
                || recurringExpenseRepository.usesKind(id)
                || expenseTemplateRepository.usesKind(id);
        if (used) {
            throw new FinanceRuleViolationException("finance.kind.used");
        }
        HighlightedKinds highlighted = highlightedKindsRepository.current();
        HighlightedKinds kept = highlighted.without(id);
        highlightedKindsRepository.save(kept);
        MonthlyLimits limits = monthlyLimitsRepository.current();
        MonthlyLimits keptLimits = limits.without(id);
        monthlyLimitsRepository.save(keptLimits);
        expenseKindRepository.remove(id);
    }

    private void save(ExpenseKind kind) {
        String key = kind.details().name().key();
        boolean taken = expenseKindRepository.all().stream()
                .filter(other -> !other.id().equals(kind.id()))
                .anyMatch(other -> other.details().name().key().equals(key));
        if (taken) {
            throw new FinanceRuleViolationException("finance.kind.nameTaken");
        }
        expenseKindRepository.save(kind);
    }

    private ExpenseKindView viewOf(ExpenseKind kind) {
        ExpenseKindDetails details = kind.details();
        return new ExpenseKindView(
                kind.id().value(), details.name().value(), details.icon().value(), details.purpose(), kind.archived());
    }
}
