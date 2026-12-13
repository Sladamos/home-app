package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentRepository;
import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.contents.FinanceContentsRepository;
import com.sladamos.finance.domain.contents.FinanceSettings;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.kind.HighlightedKindsRepository;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.limit.MonthlyLimitsRepository;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class JpaFinanceContentsRepository implements FinanceContentsRepository {

    private final AccountRepository accountRepository;
    private final ExpenseKindRepository expenseKindRepository;
    private final HighlightedKindsRepository highlightedKindsRepository;
    private final MonthlyLimitsRepository monthlyLimitsRepository;
    private final OperationRepository operationRepository;
    private final AssignmentRepository assignmentRepository;
    private final FinanceTables financeTables;

    public JpaFinanceContentsRepository(
            AccountRepository accountRepository,
            ExpenseKindRepository expenseKindRepository,
            HighlightedKindsRepository highlightedKindsRepository,
            MonthlyLimitsRepository monthlyLimitsRepository,
            OperationRepository operationRepository,
            AssignmentRepository assignmentRepository,
            FinanceTables financeTables) {
        this.accountRepository = accountRepository;
        this.expenseKindRepository = expenseKindRepository;
        this.highlightedKindsRepository = highlightedKindsRepository;
        this.monthlyLimitsRepository = monthlyLimitsRepository;
        this.operationRepository = operationRepository;
        this.assignmentRepository = assignmentRepository;
        this.financeTables = financeTables;
    }

    @Override
    public FinanceContents current() {
        List<Account> accounts = accountRepository.all();
        List<ExpenseKind> kinds = expenseKindRepository.all();
        HighlightedKinds highlightedKinds = highlightedKindsRepository.current();
        MonthlyLimits monthlyLimits = monthlyLimitsRepository.current();
        FinanceSettings settings = new FinanceSettings(highlightedKinds, monthlyLimits);
        List<Operation> operations = operationRepository.newestFirst();
        List<Assignment> assignments = assignmentRepository.newestFirst();
        return new FinanceContents(accounts, kinds, settings, operations, assignments);
    }

    @Override
    public void replace(FinanceContents contents) {
        financeTables.clear();
        financeTables.fill(contents);
        FinanceSettings settings = contents.settings();
        highlightedKindsRepository.save(settings.highlightedKinds());
        monthlyLimitsRepository.save(settings.monthlyLimits());
    }
}
