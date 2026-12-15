package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.operation.Income;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record RecurringIncome(RecurringIncomeId id, RecurringIncomeDetails details, MonthlySchedule schedule) {

    public RecurringIncome afterBooking() {
        return new RecurringIncome(id, details, schedule.afterBooking());
    }

    public Operation operationOf(BookedMonth bookedMonth) {
        byte[] seed = (id.value() + "/" + bookedMonth.month()).getBytes(StandardCharsets.UTF_8);
        OperationId operationId = new OperationId(UUID.nameUUIDFromBytes(seed));
        OperationNote note = new OperationNote(bookedMonth.date(), details.title(), "");
        IncomeOrigin origin = new IncomeOrigin(details.source(), IncomePurpose.UNKNOWN);
        Income income = new Income(details.accountId(), bookedMonth.amount(), origin);
        return new Operation(operationId, note, income);
    }
}
