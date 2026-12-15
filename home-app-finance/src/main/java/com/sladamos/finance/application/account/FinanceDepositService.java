package com.sladamos.finance.application.account;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.operation.AccountRoute;
import com.sladamos.finance.domain.operation.Income;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.operation.Transfer;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import com.sladamos.finance.domain.recurring.RecurringIncomeRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceDepositService {

    private final AccountRepository accountRepository;
    private final OperationRepository operationRepository;
    private final RecurringExpenseRepository recurringExpenseRepository;
    private final RecurringIncomeRepository recurringIncomeRepository;

    public FinanceDepositService(
            AccountRepository accountRepository,
            OperationRepository operationRepository,
            RecurringExpenseRepository recurringExpenseRepository,
            RecurringIncomeRepository recurringIncomeRepository) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.recurringIncomeRepository = recurringIncomeRepository;
    }

    public void end(EndDepositCommand command) {
        Account deposit = accountRepository.get(command.depositId());
        Optional<Operation> alreadyReturned = operationRepository.findById(command.transferId());
        if (alreadyReturned.isPresent()) {
            return;
        }
        if (!deposit.isOpenDeposit()) {
            throw new FinanceRuleViolationException("finance.deposit.notOpen");
        }
        AccountId depositId = deposit.id();
        if (recurringExpenseRepository.usesAccount(depositId) || recurringIncomeRepository.usesAccount(depositId)) {
            throw new FinanceRuleViolationException("finance.account.recurring");
        }
        if (accountRepository.findById(command.targetId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownAccount");
        }
        Operation transfer = transferOf(command);
        operationRepository.save(transfer);
        command.depositReturn()
                .interest()
                .map(interest -> interestOf(command, interest))
                .ifPresent(operationRepository::save);
        Account ended = deposit.withArchived(true);
        accountRepository.save(ended);
    }

    private Operation transferOf(EndDepositCommand command) {
        AccountRoute route = new AccountRoute(command.depositId(), command.targetId());
        MoneyAmount paidIn = command.depositReturn().paidIn();
        OperationNote note = new OperationNote(command.interestNote().date(), "", "");
        return new Operation(command.transferId(), note, new Transfer(route, paidIn));
    }

    private Operation interestOf(EndDepositCommand command, MoneyAmount interest) {
        IncomeOrigin origin = new IncomeOrigin(IncomeSource.INTEREST, IncomePurpose.UNKNOWN);
        Income income = new Income(command.targetId(), interest, origin);
        return new Operation(command.interestId(), command.interestNote(), income);
    }
}
