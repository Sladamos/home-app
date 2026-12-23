package com.sladamos.finance.application.recurring;

import com.sladamos.finance.application.assignment.FinanceAssignmentService;
import com.sladamos.finance.application.assignment.PutAssignmentCommand;
import com.sladamos.finance.application.operation.FinanceOperationService;
import com.sladamos.finance.application.operation.PutOperationCommand;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.IncomeMonthBooking;
import com.sladamos.finance.domain.recurring.IncomeStep;
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceIncomeStepService {

    private final AccountRepository accountRepository;
    private final FinanceOperationService financeOperationService;
    private final FinanceAssignmentService financeAssignmentService;

    public FinanceIncomeStepService(
            AccountRepository accountRepository,
            FinanceOperationService financeOperationService,
            FinanceAssignmentService financeAssignmentService) {
        this.accountRepository = accountRepository;
        this.financeOperationService = financeOperationService;
        this.financeAssignmentService = financeAssignmentService;
    }

    public void ensurePossible(RecurringIncomeDetails details) {
        List<IncomeStep> steps = details.steps();
        steps.stream().filter(IncomeStep::isTransfer).map(IncomeStep::accountId).forEach(this::ensureOpenAccount);
        boolean assigns = steps.stream().anyMatch(IncomeStep::isAssignment);
        if (assigns) {
            ensureEverydayAccount(details.accountId());
        }
    }

    public void book(RecurringIncome recurringIncome, IncomeMonthBooking incomeMonthBooking) {
        BookedMonth bookedMonth = incomeMonthBooking.bookedMonth();
        RecurringIncomeDetails monthDetails = incomeMonthBooking.monthDetails();
        List<Operation> transfers = recurringIncome.transfersOf(bookedMonth, monthDetails);
        transfers.stream().map(PutOperationCommand::new).forEach(financeOperationService::put);
        List<Assignment> assignments = recurringIncome.assignmentsOf(bookedMonth, monthDetails);
        assignments.stream().map(PutAssignmentCommand::new).forEach(financeAssignmentService::put);
    }

    private void ensureOpenAccount(AccountId accountId) {
        Account account = accountOf(accountId);
        if (account.archived()) {
            throw new FinanceRuleViolationException("finance.recurring.archivedAccount");
        }
    }

    private void ensureEverydayAccount(AccountId accountId) {
        Account account = accountOf(accountId);
        if (!account.isEveryday()) {
            throw new FinanceRuleViolationException("finance.assignment.account");
        }
    }

    private Account accountOf(AccountId accountId) {
        return accountRepository
                .findById(accountId)
                .orElseThrow(() -> new FinanceRuleViolationException("finance.operation.unknownAccount"));
    }
}
