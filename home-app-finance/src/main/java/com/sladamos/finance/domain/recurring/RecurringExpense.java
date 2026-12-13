package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.operation.Expense;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Purchase;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record RecurringExpense(RecurringExpenseId id, RecurringExpenseDetails details, MonthlySchedule schedule) {

    public boolean isDueOn(LocalDate today) {
        return !schedule.nextDate().isAfter(today);
    }

    public RecurringExpense afterBooking() {
        return new RecurringExpense(id, details, schedule.afterBooking());
    }

    public Operation nextOperation() {
        LocalDate date = schedule.nextDate();
        byte[] seed = (id.value() + "/" + schedule.nextMonth()).getBytes(StandardCharsets.UTF_8);
        OperationId operationId = new OperationId(UUID.nameUUIDFromBytes(seed));
        OperationNote note = new OperationNote(date, details.title(), "");
        Purchase purchase = new Purchase("", Set.of(), List.of(details.part()));
        Expense expense = new Expense(details.accountId(), purchase);
        return new Operation(operationId, note, expense);
    }
}
