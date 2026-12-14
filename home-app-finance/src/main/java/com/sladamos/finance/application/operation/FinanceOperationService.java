package com.sladamos.finance.application.operation;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.operation.Purchase;
import com.sladamos.finance.domain.phone.PhoneExpenseId;
import com.sladamos.finance.domain.phone.PhoneExpenseRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceOperationService {

    private final OperationRepository operationRepository;
    private final AccountRepository accountRepository;
    private final ExpenseKindRepository expenseKindRepository;
    private final FinanceDebtService financeDebtService;
    private final FinanceRefundService financeRefundService;
    private final PhoneExpenseRepository phoneExpenseRepository;
    private final OperationViewMapper operationViewMapper;

    public FinanceOperationService(
            OperationRepository operationRepository,
            AccountRepository accountRepository,
            ExpenseKindRepository expenseKindRepository,
            FinanceDebtService financeDebtService,
            FinanceRefundService financeRefundService,
            PhoneExpenseRepository phoneExpenseRepository,
            OperationViewMapper operationViewMapper) {
        this.operationRepository = operationRepository;
        this.accountRepository = accountRepository;
        this.expenseKindRepository = expenseKindRepository;
        this.financeDebtService = financeDebtService;
        this.financeRefundService = financeRefundService;
        this.phoneExpenseRepository = phoneExpenseRepository;
        this.operationViewMapper = operationViewMapper;
    }

    @Transactional(readOnly = true)
    public List<OperationView> newestFirst() {
        return operationRepository.newestFirst().stream()
                .map(operationViewMapper::viewOf)
                .toList();
    }

    @Transactional(readOnly = true)
    public OperationView operation(OperationId id) {
        Operation operation = operationRepository.get(id);
        return operationViewMapper.viewOf(operation);
    }

    public PutOutcome put(PutOperationCommand command) {
        Operation operation = command.operation();
        Optional<Operation> existing = operationRepository.findById(operation.id());
        save(operation);
        PhoneExpenseId phoneExpenseId = new PhoneExpenseId(operation.id().value());
        phoneExpenseRepository.remove(phoneExpenseId);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void patch(PatchOperationCommand command) {
        Operation operation = operationRepository.get(command.id());
        OperationNote current = operation.note();
        LocalDate date = command.date() == null ? current.date() : command.date();
        String title = command.title() == null ? current.title() : command.title();
        String description = command.description() == null ? current.description() : command.description();
        MoneyFlow flow = command.flow() == null ? operation.flow() : command.flow();
        OperationNote note = new OperationNote(date, title, description);
        Operation changed = new Operation(operation.id(), note, flow);
        save(changed);
    }

    public void remove(OperationId id) {
        financeRefundService.removeRefundsOf(id);
        financeDebtService.remove(id);
    }

    private void save(Operation operation) {
        MoneyFlow flow = operation.flow();
        boolean accountsKnown = Stream.concat(flow.from().stream(), flow.to().stream())
                .allMatch(id -> accountRepository.findById(id).isPresent());
        if (!accountsKnown) {
            throw new FinanceRuleViolationException("finance.operation.unknownAccount");
        }
        boolean kindsKnown = flow.purchase().map(Purchase::parts).stream()
                .flatMap(List::stream)
                .allMatch(part -> expenseKindRepository.findById(part.kindId()).isPresent());
        if (!kindsKnown) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
        financeRefundService.ensureFits(operation);
        financeDebtService.save(operation);
    }
}
