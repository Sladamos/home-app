package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.operation.JoinedExpenses;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceJoinService {

    private final OperationRepository operationRepository;
    private final FinanceOperationService financeOperationService;

    public FinanceJoinService(
            OperationRepository operationRepository, FinanceOperationService financeOperationService) {
        this.operationRepository = operationRepository;
        this.financeOperationService = financeOperationService;
    }

    public void join(JoinOperationsCommand command) {
        Operation kept = operationRepository.get(command.keptId());
        Operation joined = operationRepository.get(command.joinedId());
        JoinedExpenses joinedExpenses = new JoinedExpenses(kept, joined);
        List<Operation> refunds = operationRepository.refundsOf(joined.id());
        if (!refunds.isEmpty()) {
            throw new FinanceRuleViolationException("finance.join.returned");
        }
        Operation operation = joinedExpenses.operation();
        financeOperationService.remove(joined.id());
        financeOperationService.put(new PutOperationCommand(operation));
    }
}
