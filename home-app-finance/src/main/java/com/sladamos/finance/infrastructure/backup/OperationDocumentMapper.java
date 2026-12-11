package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.AccountRoute;
import com.sladamos.finance.domain.operation.Expense;
import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Income;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Purchase;
import com.sladamos.finance.domain.operation.Transfer;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.ExpensePartDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.MoneyFlowDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.OperationDocument;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class OperationDocumentMapper {

    public OperationDocument toDocument(Operation operation) {
        OperationNote note = operation.note();
        MoneyFlowDocument flow = flowDocument(operation.flow());
        return new OperationDocument(operation.id().value(), note.date(), note.title(), note.description(), flow);
    }

    public Operation toOperation(OperationDocument document) {
        if (document.flow() == null || document.flow().type() == null) {
            throw new InvalidFinanceValueException("finance.backup.format");
        }
        OperationId id = new OperationId(document.id());
        OperationNote note = new OperationNote(document.date(), document.title(), document.description());
        MoneyFlow flow = flowOf(document.flow());
        return new Operation(id, note, flow);
    }

    private MoneyFlowDocument flowDocument(MoneyFlow flow) {
        Optional<IncomeOrigin> origin = flow.origin();
        Optional<Purchase> purchase = flow.purchase();
        Set<ExpenseMarker> markers = purchase.map(Purchase::markers).orElse(Set.of());
        List<ExpensePart> parts = purchase.map(Purchase::parts).orElse(List.of());
        List<ExpensePartDocument> partDocuments =
                parts.stream().map(this::partDocument).toList();
        return new MoneyFlowDocument(
                flow.type(),
                flow.amount().cents(),
                flow.from().map(AccountId::value).orElse(null),
                flow.to().map(AccountId::value).orElse(null),
                origin.map(IncomeOrigin::source).orElse(null),
                origin.map(IncomeOrigin::purpose).orElse(null),
                purchase.map(Purchase::shop).orElse(null),
                markers,
                partDocuments);
    }

    private ExpensePartDocument partDocument(ExpensePart part) {
        return new ExpensePartDocument(
                part.kindId().value(),
                part.purpose(),
                part.name(),
                part.amount().cents());
    }

    private MoneyFlow flowOf(MoneyFlowDocument document) {
        return switch (document.type()) {
            case INCOME -> incomeOf(document);
            case TRANSFER -> transferOf(document);
            case EXPENSE -> expenseOf(document);
        };
    }

    private Income incomeOf(MoneyFlowDocument document) {
        AccountId account = new AccountId(document.toAccountId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        IncomeOrigin origin = new IncomeOrigin(document.source(), document.purpose());
        return new Income(account, amount, origin);
    }

    private Transfer transferOf(MoneyFlowDocument document) {
        AccountId from = new AccountId(document.fromAccountId());
        AccountId to = new AccountId(document.toAccountId());
        AccountRoute route = new AccountRoute(from, to);
        MoneyAmount amount = new MoneyAmount(document.amount());
        return new Transfer(route, amount);
    }

    private Expense expenseOf(MoneyFlowDocument document) {
        AccountId account = new AccountId(document.fromAccountId());
        List<ExpensePart> parts = document.parts().stream().map(this::partOf).toList();
        Purchase purchase = new Purchase(document.shop(), document.markers(), parts);
        return new Expense(account, purchase);
    }

    private ExpensePart partOf(ExpensePartDocument document) {
        ExpenseKindId kindId = new ExpenseKindId(document.kindId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        return new ExpensePart(kindId, document.purpose(), document.name(), amount);
    }
}
