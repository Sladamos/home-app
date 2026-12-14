package com.sladamos.finance.application.recurring;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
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
        ensureUsable(details);
        Optional<RecurringExpense> existing = recurringExpenseRepository.findById(command.id());
        YearMonth nextMonth = nextMonthOf(command, existing);
        MonthlySchedule schedule = scheduleSince(nextMonth, command.rhythm());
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

    private YearMonth nextMonthOf(PutRecurringExpenseCommand command, Optional<RecurringExpense> existing) {
        LocalDate startDate = command.rhythm().startDate();
        LocalDate resumedFrom = command.resumedFrom() == null ? startDate : command.resumedFrom();
        return existing.map(RecurringExpense::schedule)
                .filter(current -> current.rhythm().startDate().equals(startDate))
                .map(MonthlySchedule::nextMonth)
                .orElseGet(() -> YearMonth.from(resumedFrom));
    }

    private MonthlySchedule scheduleSince(YearMonth month, MonthlyRhythm rhythm) {
        LocalDate nextDate = rhythm.firstDateSince(month);
        LocalDate oldest = LocalDate.now(clock).minusMonths(OLDEST_START_IN_MONTHS);
        if (nextDate.isBefore(oldest)) {
            throw new FinanceRuleViolationException("finance.recurring.tooEarly");
        }
        return new MonthlySchedule(rhythm, nextDate);
    }

    private void ensureUsable(RecurringExpenseDetails details) {
        Account account = accountRepository
                .findById(details.accountId())
                .orElseThrow(() -> new FinanceRuleViolationException("finance.operation.unknownAccount"));
        if (account.archived()) {
            throw new FinanceRuleViolationException("finance.recurring.archivedAccount");
        }
        if (expenseKindRepository.findById(details.part().kindId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
    }

    private RecurringExpenseView viewOf(RecurringExpense recurringExpense) {
        RecurringExpenseDetails details = recurringExpense.details();
        ExpensePart part = details.part();
        MonthlySchedule schedule = recurringExpense.schedule();
        return new RecurringExpenseView(
                recurringExpense.id().value(),
                details.title(),
                part.amount().cents(),
                details.accountId().value(),
                part.kindId().value(),
                part.purpose(),
                schedule.rhythm().startDate(),
                schedule.rhythm().dayOfMonth(),
                schedule.nextDate());
    }
}
