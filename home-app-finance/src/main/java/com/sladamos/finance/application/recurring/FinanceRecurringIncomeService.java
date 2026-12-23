package com.sladamos.finance.application.recurring;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationRepository;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.IncomeMonthBooking;
import com.sladamos.finance.domain.recurring.IncomeStep;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import com.sladamos.finance.domain.recurring.RecurringIncomeRepository;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceRecurringIncomeService {

    private final RecurringIncomeRepository recurringIncomeRepository;
    private final OperationRepository operationRepository;
    private final FinanceRecurringScheduleService financeRecurringScheduleService;
    private final FinanceIncomeStepService financeIncomeStepService;

    public FinanceRecurringIncomeService(
            RecurringIncomeRepository recurringIncomeRepository,
            OperationRepository operationRepository,
            FinanceRecurringScheduleService financeRecurringScheduleService,
            FinanceIncomeStepService financeIncomeStepService) {
        this.recurringIncomeRepository = recurringIncomeRepository;
        this.operationRepository = operationRepository;
        this.financeRecurringScheduleService = financeRecurringScheduleService;
        this.financeIncomeStepService = financeIncomeStepService;
    }

    @Transactional(readOnly = true)
    public List<RecurringIncomeView> all() {
        return recurringIncomeRepository.all().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutRecurringIncomeCommand command) {
        RecurringIncomeDetails details = command.details();
        financeRecurringScheduleService.ensureOpenAccount(details.accountId());
        financeIncomeStepService.ensurePossible(details);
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
        RecurringIncomeDetails details = recurringIncome.details();
        List<IncomeStep> monthSteps = command.monthSteps().orElse(details.steps());
        RecurringIncomeDetails monthDetails = details.forMonth(bookedMonth.amount(), monthSteps);
        financeIncomeStepService.ensurePossible(monthDetails);
        Operation operation = recurringIncome.operationOf(bookedMonth);
        if (operationRepository.findById(operation.id()).isEmpty()) {
            operationRepository.save(operation);
        }
        IncomeMonthBooking incomeMonthBooking = new IncomeMonthBooking(bookedMonth, monthDetails);
        financeIncomeStepService.book(recurringIncome, incomeMonthBooking);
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
                schedule.nextDate(),
                details.steps().stream().map(this::stepViewOf).toList());
    }

    private IncomeStepView stepViewOf(IncomeStep step) {
        UUID accountId = step.isTransfer() ? step.accountId().value() : null;
        return new IncomeStepView(step.type(), step.amount().cents(), accountId, step.purpose());
    }
}
