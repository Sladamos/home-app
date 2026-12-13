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
    private final OperationRepository operationRepository;
    private final AssignmentRepository assignmentRepository;
    private final FinanceSettingsStore financeSettingsStore;
    private final FinanceTables financeTables;

    public JpaFinanceContentsRepository(
            AccountRepository accountRepository,
            ExpenseKindRepository expenseKindRepository,
            OperationRepository operationRepository,
            AssignmentRepository assignmentRepository,
            FinanceSettingsStore financeSettingsStore,
            FinanceTables financeTables) {
        this.accountRepository = accountRepository;
        this.expenseKindRepository = expenseKindRepository;
        this.operationRepository = operationRepository;
        this.assignmentRepository = assignmentRepository;
        this.financeSettingsStore = financeSettingsStore;
        this.financeTables = financeTables;
    }

    @Override
    public FinanceContents current() {
        List<Account> accounts = accountRepository.all();
        List<ExpenseKind> kinds = expenseKindRepository.all();
        FinanceSettings settings = financeSettingsStore.current();
        List<Operation> operations = operationRepository.newestFirst();
        List<Assignment> assignments = assignmentRepository.newestFirst();
        return new FinanceContents(accounts, kinds, settings, operations, assignments);
    }

    @Override
    public void replace(FinanceContents contents) {
        financeTables.clear();
        financeTables.fill(contents);
        financeSettingsStore.save(contents.settings());
    }
}
