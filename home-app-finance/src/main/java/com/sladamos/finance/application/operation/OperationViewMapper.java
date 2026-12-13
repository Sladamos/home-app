package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.operation.DebtTerms;
import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Purchase;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OperationViewMapper {

    public OperationView viewOf(Operation operation) {
        OperationNote note = operation.note();
        MoneyFlowView flow = flowView(operation.flow());
        return new OperationView(operation.id().value(), note.date(), note.title(), note.description(), flow);
    }

    private MoneyFlowView flowView(MoneyFlow flow) {
        List<ExpenseMarker> markers =
                flow.purchase().map(Purchase::markers).map(List::copyOf).orElse(List.of());
        List<ExpensePart> parts = flow.purchase().map(Purchase::parts).orElse(List.of());
        List<ExpensePartView> partViews = parts.stream().map(this::partView).toList();
        return new MoneyFlowView(
                flow.type(),
                flow.amount().cents(),
                flow.from().map(AccountId::value).orElse(null),
                flow.to().map(AccountId::value).orElse(null),
                flow.origin().map(IncomeOrigin::source).orElse(null),
                flow.origin().map(IncomeOrigin::purpose).orElse(null),
                flow.purchase().map(Purchase::shop).orElse(null),
                markers,
                partViews,
                flow.terms().map(DebtTerms::person).orElse(null),
                flow.terms().map(DebtTerms::dueDate).orElse(null),
                flow.settledDebt().map(OperationId::value).orElse(null),
                flow.refundedExpense().map(OperationId::value).orElse(null));
    }

    private ExpensePartView partView(ExpensePart part) {
        return new ExpensePartView(
                part.kindId().value(),
                part.purpose(),
                part.name(),
                part.amount().cents());
    }
}
