package com.sladamos.finance.application.account;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.account.AccountType;
import com.sladamos.finance.domain.assignment.AssignmentRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import com.sladamos.finance.domain.recurring.RecurringIncomeRepository;
import com.sladamos.finance.domain.template.ExpenseTemplateRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceAccountService {

    private final AccountRepository accountRepository;
    private final OperationRepository operationRepository;
    private final AssignmentRepository assignmentRepository;
    private final RecurringExpenseRepository recurringExpenseRepository;
    private final RecurringIncomeRepository recurringIncomeRepository;
    private final ExpenseTemplateRepository expenseTemplateRepository;

    public FinanceAccountService(
            AccountRepository accountRepository,
            OperationRepository operationRepository,
            AssignmentRepository assignmentRepository,
            RecurringExpenseRepository recurringExpenseRepository,
            RecurringIncomeRepository recurringIncomeRepository,
            ExpenseTemplateRepository expenseTemplateRepository) {
        this.accountRepository = accountRepository;
        this.operationRepository = operationRepository;
        this.assignmentRepository = assignmentRepository;
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.recurringIncomeRepository = recurringIncomeRepository;
        this.expenseTemplateRepository = expenseTemplateRepository;
    }

    @Transactional(readOnly = true)
    public List<AccountView> all() {
        return accountRepository.all().stream().map(this::viewOf).toList();
    }

    @Transactional(readOnly = true)
    public AccountView account(AccountId id) {
        Account account = accountRepository.get(id);
        return viewOf(account);
    }

    public PutOutcome put(PutAccountCommand command) {
        Optional<Account> existing = accountRepository.findById(command.id());
        existing.ifPresent(this::ensureNotCash);
        Account account = existing.map(known -> known.withDetails(command.details()))
                .orElseGet(() -> new Account(command.id(), command.details(), false));
        save(account);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void patch(PatchAccountCommand command) {
        Account account = accountRepository.get(command.id());
        ensureNotCash(account);
        AccountDetails current = account.details();
        FinanceName name = command.name() == null ? current.name() : command.name();
        FinanceIcon icon = command.icon() == null ? current.icon() : command.icon();
        AccountType type = command.type() == null ? current.type() : command.type();
        boolean archived = command.archived() == null ? account.archived() : command.archived();
        if (archived && !account.archived()) {
            ensureNoRecurringOperations(account);
        }
        AccountDetails details = new AccountDetails(name, icon, type);
        Account changed = account.withDetails(details).withArchived(archived);
        save(changed);
    }

    public void changeOrder(ChangeAccountOrderCommand command) {
        Set<AccountId> known = accountRepository.all().stream().map(Account::id).collect(Collectors.toSet());
        Set<AccountId> ordered = new HashSet<>(command.order());
        if (command.order().size() != ordered.size() || !ordered.equals(known)) {
            throw new FinanceRuleViolationException("finance.account.order");
        }
        accountRepository.saveOrder(command.order());
    }

    public void remove(AccountId id) {
        Optional<Account> removed = accountRepository.findById(id);
        if (removed.isEmpty()) {
            return;
        }
        ensureNotCash(removed.get());
        boolean used = operationRepository.usesAccount(id)
                || assignmentRepository.usesAccount(id)
                || recurringExpenseRepository.usesAccount(id)
                || recurringIncomeRepository.usesAccount(id)
                || expenseTemplateRepository.usesAccount(id);
        if (used) {
            throw new FinanceRuleViolationException("finance.account.used");
        }
        accountRepository.remove(id);
    }

    private void save(Account account) {
        ensureNotCash(account);
        ensureNameIsFree(account);
        accountRepository.save(account);
    }

    private void ensureNotCash(Account account) {
        if (account.isCash()) {
            throw new FinanceRuleViolationException("finance.account.cash");
        }
    }

    private void ensureNoRecurringOperations(Account account) {
        AccountId id = account.id();
        if (recurringExpenseRepository.usesAccount(id) || recurringIncomeRepository.usesAccount(id)) {
            throw new FinanceRuleViolationException("finance.account.recurring");
        }
    }

    private void ensureNameIsFree(Account named) {
        String key = named.details().name().key();
        boolean taken = accountRepository.all().stream()
                .filter(account -> !account.id().equals(named.id()))
                .anyMatch(account -> account.details().name().key().equals(key));
        if (taken) {
            throw new FinanceRuleViolationException("finance.account.nameTaken");
        }
    }

    private AccountView viewOf(Account account) {
        AccountDetails details = account.details();
        return new AccountView(
                account.id().value(),
                details.name().value(),
                details.icon().value(),
                details.type(),
                account.archived());
    }
}
