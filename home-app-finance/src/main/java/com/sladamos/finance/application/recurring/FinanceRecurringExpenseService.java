package com.sladamos.finance.application.recurring;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceRecurringExpenseService {

    private static final int OLDEST_START_IN_MONTHS = 12;

    private final RecurringExpenseRepository recurringExpenseRepository;
    private final OperationRepository operationRepository;
    private final AccountRepository accountRepository;
    private final ExpenseKindRepository expenseKindRepository;
    private final Clock clock;

    public FinanceRecurringExpenseService(
            RecurringExpenseRepository recurringExpenseRepository,
            OperationRepository operationRepository,
            AccountRepository accountRepository,
            ExpenseKindRepository expenseKindRepository,
            @Qualifier("financeClock") Clock clock) {
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.operationRepository = operationRepository;
        this.accountRepository = accountRepository;
        this.expenseKindRepository = expenseKindRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RecurringExpenseView> all() {
        return recurringExpenseRepository.all().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutRecurringExpenseCommand command) {
        RecurringExpenseDetails details = command.details();
        ensureKnown(details);
        Optional<RecurringExpense> existing = recurringExpenseRepository.findById(command.id());
        MonthlySchedule schedule = existing.map(RecurringExpense::schedule)
                .filter(current -> current.nextDate().equals(command.nextDate()))
                .orElseGet(() -> scheduleFrom(command.nextDate()));
        RecurringExpense recurringExpense = new RecurringExpense(command.id(), details, schedule);
        book(recurringExpense);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void remove(RecurringExpenseId id) {
        recurringExpenseRepository.remove(id);
    }

    public void bookDue() {
        LocalDate today = LocalDate.now(clock);
        recurringExpenseRepository.all().stream()
                .filter(recurringExpense -> recurringExpense.isDueOn(today))
                .forEach(this::book);
    }

    private void book(RecurringExpense recurringExpense) {
        LocalDate today = LocalDate.now(clock);
        RecurringExpense current = recurringExpense;
        while (current.isDueOn(today)) {
            saveUnlessBooked(current.nextOperation());
            current = current.afterBooking();
        }
        recurringExpenseRepository.save(current);
    }

    private void saveUnlessBooked(Operation operation) {
        if (operationRepository.findById(operation.id()).isEmpty()) {
            operationRepository.save(operation);
        }
    }

    private MonthlySchedule scheduleFrom(LocalDate nextDate) {
        MonthlySchedule schedule = new MonthlySchedule(nextDate, 0);
        LocalDate oldest = LocalDate.now(clock).minusMonths(OLDEST_START_IN_MONTHS);
        if (nextDate.isBefore(oldest)) {
            throw new FinanceRuleViolationException("finance.recurring.tooEarly");
        }
        return schedule;
    }

    private void ensureKnown(RecurringExpenseDetails details) {
        if (accountRepository.findById(details.accountId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownAccount");
        }
        if (expenseKindRepository.findById(details.part().kindId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
    }

    private RecurringExpenseView viewOf(RecurringExpense recurringExpense) {
        RecurringExpenseDetails details = recurringExpense.details();
        ExpensePart part = details.part();
        return new RecurringExpenseView(
                recurringExpense.id().value(),
                details.title(),
                part.amount().cents(),
                details.accountId().value(),
                part.kindId().value(),
                part.purpose(),
                recurringExpense.schedule().nextDate());
    }
}
