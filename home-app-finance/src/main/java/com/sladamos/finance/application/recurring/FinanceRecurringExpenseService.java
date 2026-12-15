package com.sladamos.finance.application.recurring;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceRecurringExpenseService {

    private final RecurringExpenseRepository recurringExpenseRepository;
    private final OperationRepository operationRepository;
    private final ExpenseKindRepository expenseKindRepository;
    private final FinanceRecurringScheduleService financeRecurringScheduleService;

    public FinanceRecurringExpenseService(
            RecurringExpenseRepository recurringExpenseRepository,
            OperationRepository operationRepository,
            ExpenseKindRepository expenseKindRepository,
            FinanceRecurringScheduleService financeRecurringScheduleService) {
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.operationRepository = operationRepository;
        this.expenseKindRepository = expenseKindRepository;
        this.financeRecurringScheduleService = financeRecurringScheduleService;
    }

    @Transactional(readOnly = true)
    public List<RecurringExpenseView> all() {
        return recurringExpenseRepository.all().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutRecurringExpenseCommand command) {
        RecurringExpenseDetails details = command.details();
        financeRecurringScheduleService.ensureOpenAccount(details.accountId());
        if (expenseKindRepository.findById(details.part().kindId()).isEmpty()) {
            throw new FinanceRuleViolationException("finance.operation.unknownKind");
        }
        Optional<RecurringExpense> existing = recurringExpenseRepository.findById(command.id());
        Optional<MonthlySchedule> currentSchedule = existing.map(RecurringExpense::schedule);
        MonthlySchedule schedule = financeRecurringScheduleService.scheduleOf(command.plannedRhythm(), currentSchedule);
        RecurringExpense recurringExpense = new RecurringExpense(command.id(), details, schedule);
        recurringExpenseRepository.save(recurringExpense);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public PutOutcome bookMonth(BookRecurringExpenseMonthCommand command) {
        RecurringExpense recurringExpense = recurringExpenseOf(command.id());
        BookedMonth bookedMonth = command.bookedMonth();
        MonthlySchedule schedule = recurringExpense.schedule();
        if (!financeRecurringScheduleService.needsBooking(schedule, bookedMonth.month())) {
            return PutOutcome.ALREADY_EXISTED;
        }
        Operation operation = recurringExpense.operationOf(bookedMonth);
        if (operationRepository.findById(operation.id()).isEmpty()) {
            operationRepository.save(operation);
        }
        RecurringExpense booked = recurringExpense.afterBooking();
        recurringExpenseRepository.save(booked);
        return PutOutcome.CREATED;
    }

    public PutOutcome skipMonth(RecurringExpenseId id, YearMonth month) {
        RecurringExpense recurringExpense = recurringExpenseOf(id);
        MonthlySchedule schedule = recurringExpense.schedule();
        if (!financeRecurringScheduleService.needsBooking(schedule, month)) {
            return PutOutcome.ALREADY_EXISTED;
        }
        RecurringExpense skipped = recurringExpense.afterBooking();
        recurringExpenseRepository.save(skipped);
        return PutOutcome.CREATED;
    }

    public void remove(RecurringExpenseId id) {
        recurringExpenseRepository.remove(id);
    }

    private RecurringExpense recurringExpenseOf(RecurringExpenseId id) {
        return recurringExpenseRepository
                .findById(id)
                .orElseThrow(() -> new FinanceNotFoundException("finance.recurring.notFound"));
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
