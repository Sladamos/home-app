package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.operation.ChangedLoan;
import com.sladamos.finance.domain.operation.Debt;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationRepository;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceDebtService {

    private final OperationRepository operationRepository;

    public FinanceDebtService(OperationRepository operationRepository) {
        this.operationRepository = operationRepository;
    }

    public void save(Operation operation) {
        operation.flow().settledDebt().ifPresent(debtId -> ensureDebtAccepts(debtId, operation));
        List<Operation> settlements = operationRepository.settlementsOf(operation.id());
        boolean loan = operation.flow().terms().isPresent();
        if (loan || !settlements.isEmpty()) {
            Debt debt = new ChangedLoan(operation, settlements).debt();
            debt.settlements().forEach(operationRepository::save);
        }
        operationRepository.save(operation);
    }

    public void remove(OperationId id) {
        List<Operation> settlements = operationRepository.settlementsOf(id);
        settlements.stream().map(Operation::id).forEach(operationRepository::remove);
        operationRepository.remove(id);
    }

    private void ensureDebtAccepts(OperationId debtId, Operation settlement) {
        Operation loan = operationRepository
                .findById(debtId)
                .orElseThrow(() -> new FinanceRuleViolationException("finance.debt.unknown"));
        List<Operation> saved = operationRepository.settlementsOf(debtId);
        Stream<Operation> others =
                saved.stream().filter(operation -> !operation.id().equals(settlement.id()));
        List<Operation> settlements =
                Stream.concat(others, Stream.of(settlement)).toList();
        new Debt(loan, settlements);
    }
}
