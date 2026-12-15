package com.sladamos.finance.application.recurring;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import com.sladamos.finance.domain.recurring.RecurringIncomeRepository;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceRecurringIncomeService {

    private final RecurringIncomeRepository recurringIncomeRepository;
    private final OperationRepository operationRepository;
    private final FinanceRecurringScheduleService financeRecurringScheduleService;

    public FinanceRecurringIncomeService(
            RecurringIncomeRepository recurringIncomeRepository,
            OperationRepository operationRepository,
            FinanceRecurringScheduleService financeRecurringScheduleService) {
        this.recurringIncomeRepository = recurringIncomeRepository;
        this.operationRepository = operationRepository;
        this.financeRecurringScheduleService = financeRecurringScheduleService;
    }

    @Transactional(readOnly = true)
    public List<RecurringIncomeView> all() {
        return recurringIncomeRepository.all().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutRecurringIncomeCommand command) {
        RecurringIncomeDetails details = command.details();
        financeRecurringScheduleService.ensureOpenAccount(details.accountId());
        Optional<RecurringIncome> existing = recurringIncomeRepository.findById(command.id());
        Optional<MonthlySchedule> currentSchedule = existing.map(RecurringIncome::schedule);
        MonthlySchedule schedule = financeRecurringScheduleService.scheduleOf(command.plannedRhythm(), currentSchedule);
        RecurringIncome recurringIncome = new RecurringIncome(command.id(), details, schedule);
        recurringIncomeRepository.save(recurringIncome);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public PutOutcome bookMonth(BookRecurringIncomeMonthCommand command) {
        RecurringIncome recurringIncome = recurringIncomeOf(command.id());
        BookedMonth bookedMonth = command.bookedMonth();
        MonthlySchedule schedule = recurringIncome.schedule();
        if (!financeRecurringScheduleService.needsBooking(schedule, bookedMonth.month())) {
            return PutOutcome.ALREADY_EXISTED;
        }
        Operation operation = recurringIncome.operationOf(bookedMonth);
        if (operationRepository.findById(operation.id()).isEmpty()) {
            operationRepository.save(operation);
        }
        RecurringIncome booked = recurringIncome.afterBooking();
        recurringIncomeRepository.save(booked);
        return PutOutcome.CREATED;
    }

    public PutOutcome skipMonth(RecurringIncomeId id, YearMonth month) {
        RecurringIncome recurringIncome = recurringIncomeOf(id);
        MonthlySchedule schedule = recurringIncome.schedule();
        if (!financeRecurringScheduleService.needsBooking(schedule, month)) {
            return PutOutcome.ALREADY_EXISTED;
        }
        RecurringIncome skipped = recurringIncome.afterBooking();
        recurringIncomeRepository.save(skipped);
        return PutOutcome.CREATED;
    }

    public void remove(RecurringIncomeId id) {
        recurringIncomeRepository.remove(id);
    }

    private RecurringIncome recurringIncomeOf(RecurringIncomeId id) {
        return recurringIncomeRepository
                .findById(id)
                .orElseThrow(() -> new FinanceNotFoundException("finance.recurring.notFound"));
    }

    private RecurringIncomeView viewOf(RecurringIncome recurringIncome) {
        RecurringIncomeDetails details = recurringIncome.details();
        MonthlySchedule schedule = recurringIncome.schedule();
        return new RecurringIncomeView(
                recurringIncome.id().value(),
                details.title(),
                details.amount().cents(),
                details.accountId().value(),
                details.source(),
                schedule.rhythm().startDate(),
                schedule.rhythm().dayOfMonth(),
                schedule.nextDate());
    }
}
