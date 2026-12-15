package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.operation.Expense;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Purchase;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record RecurringExpense(RecurringExpenseId id, RecurringExpenseDetails details, MonthlySchedule schedule) {

    public RecurringExpense afterBooking() {
        return new RecurringExpense(id, details, schedule.afterBooking());
    }

    public Operation operationOf(BookedMonth bookedMonth) {
        byte[] seed = (id.value() + "/" + bookedMonth.month()).getBytes(StandardCharsets.UTF_8);
        OperationId operationId = new OperationId(UUID.nameUUIDFromBytes(seed));
        OperationNote note = new OperationNote(bookedMonth.date(), details.title(), "");
        ExpensePart plannedPart = details.part();
        ExpensePart part =
                new ExpensePart(plannedPart.kindId(), plannedPart.purpose(), plannedPart.name(), bookedMonth.amount());
        Purchase purchase = new Purchase("", Set.of(), List.of(part));
        Expense expense = new Expense(details.accountId(), purchase);
        return new Operation(operationId, note, expense);
    }
}
