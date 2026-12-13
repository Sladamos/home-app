package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record RefundedExpense(Operation expense, List<Operation> refunds) {

    public RefundedExpense {
        refunds = List.copyOf(refunds);
        MoneyFlow flow = expense.flow();
        boolean refundable =
                flow.type() == OperationType.EXPENSE && flow.settledDebt().isEmpty();
        ensure(refundable, "finance.refund.unknown");
        LocalDate bought = expense.note().date();
        ensure(refunds.stream().noneMatch(refund -> refund.note().date().isBefore(bought)), "finance.refund.tooEarly");
        Map<BoughtItem, Long> paid = centsOfItems(List.of(expense));
        Map<BoughtItem, Long> refunded = centsOfItems(refunds);
        ensure(
                refunded.entrySet().stream().allMatch(item -> item.getValue() <= paid.getOrDefault(item.getKey(), 0L)),
                "finance.refund.tooMuch");
    }

    private Map<BoughtItem, Long> centsOfItems(List<Operation> operations) {
        return operations.stream()
                .flatMap(operation -> operation.flow().purchase().stream())
                .flatMap(purchase -> purchase.parts().stream())
                .collect(Collectors.groupingBy(
                        part -> new BoughtItem(part.kindId(), part.purpose(), part.name()),
                        Collectors.summingLong(part -> part.amount().cents())));
    }

    private void ensure(boolean fitting, String messageKey) {
        if (!fitting) {
            throw new FinanceRuleViolationException(messageKey);
        }
    }
}
