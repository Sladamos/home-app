package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.operation.RefundedExpense;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceRefundService {

    private final OperationRepository operationRepository;

    public FinanceRefundService(OperationRepository operationRepository) {
        this.operationRepository = operationRepository;
    }

    @Transactional(readOnly = true)
    public void ensureFits(Operation operation) {
        operation.flow().refundedExpense().ifPresent(expenseId -> ensureExpenseAccepts(expenseId, operation));
        List<Operation> refunds = operationRepository.refundsOf(operation.id());
        if (!refunds.isEmpty()) {
            new RefundedExpense(operation, refunds);
        }
    }

    public void removeRefundsOf(OperationId expenseId) {
        List<Operation> refunds = operationRepository.refundsOf(expenseId);
        refunds.stream().map(Operation::id).forEach(operationRepository::remove);
    }

    private void ensureExpenseAccepts(OperationId expenseId, Operation refund) {
        Operation expense = operationRepository
                .findById(expenseId)
                .orElseThrow(() -> new FinanceRuleViolationException("finance.refund.unknown"));
        List<Operation> saved = operationRepository.refundsOf(expenseId);
        Stream<Operation> others =
                saved.stream().filter(operation -> !operation.id().equals(refund.id()));
        List<Operation> refunds = Stream.concat(others, Stream.of(refund)).toList();
        new RefundedExpense(expense, refunds);
    }
}
