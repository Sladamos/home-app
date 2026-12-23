package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.PurposeShare;
import com.sladamos.finance.domain.operation.AccountRoute;
import com.sladamos.finance.domain.operation.Income;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Transfer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

public record RecurringIncome(RecurringIncomeId id, RecurringIncomeDetails details, MonthlySchedule schedule) {

    public RecurringIncome afterBooking() {
        return new RecurringIncome(id, details, schedule.afterBooking());
    }

    public Operation operationOf(BookedMonth bookedMonth) {
        OperationId operationId = new OperationId(idOf(bookedMonth.month().toString()));
        OperationNote note = new OperationNote(bookedMonth.date(), details.title(), "");
        IncomeOrigin origin = new IncomeOrigin(details.source(), IncomePurpose.UNKNOWN);
        Income income = new Income(details.accountId(), bookedMonth.amount(), origin);
        return new Operation(operationId, note, income);
    }

    public List<Operation> transfersOf(BookedMonth bookedMonth, RecurringIncomeDetails monthDetails) {
        List<IncomeStep> steps = monthDetails.steps();
        return IntStream.range(0, steps.size())
                .filter(place -> steps.get(place).isTransfer())
                .mapToObj(place -> transferOf(bookedMonth, new PlacedStep(steps.get(place), place)))
                .toList();
    }

    public List<Assignment> assignmentsOf(BookedMonth bookedMonth, RecurringIncomeDetails monthDetails) {
        List<IncomeStep> steps = monthDetails.steps();
        return IntStream.range(0, steps.size())
                .filter(place -> steps.get(place).isAssignment())
                .mapToObj(place -> assignmentOf(bookedMonth, new PlacedStep(steps.get(place), place)))
                .toList();
    }

    private Operation transferOf(BookedMonth bookedMonth, PlacedStep placedStep) {
        IncomeStep step = placedStep.step();
        OperationId operationId = new OperationId(idOf(stepSeed(bookedMonth, placedStep.place())));
        OperationNote note = new OperationNote(bookedMonth.date(), details.title(), "");
        AccountRoute route = new AccountRoute(details.accountId(), step.accountId());
        return new Operation(operationId, note, new Transfer(route, step.amount()));
    }

    private Assignment assignmentOf(BookedMonth bookedMonth, PlacedStep placedStep) {
        IncomeStep step = placedStep.step();
        AssignmentId assignmentId = new AssignmentId(idOf(stepSeed(bookedMonth, placedStep.place())));
        PurposeShare share = new PurposeShare(step.purpose(), step.amount());
        return new Assignment(assignmentId, details.accountId(), share, bookedMonth.date());
    }

    private String stepSeed(BookedMonth bookedMonth, int place) {
        return bookedMonth.month() + "/step/" + place;
    }

    private UUID idOf(String seed) {
        byte[] bytes = (id.value() + "/" + seed).getBytes(StandardCharsets.UTF_8);
        return UUID.nameUUIDFromBytes(bytes);
    }

    private record PlacedStep(IncomeStep step, int place) {}
}
