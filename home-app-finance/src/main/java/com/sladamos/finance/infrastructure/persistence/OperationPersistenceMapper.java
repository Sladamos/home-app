package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.AccountRoute;
import com.sladamos.finance.domain.operation.Borrowed;
import com.sladamos.finance.domain.operation.BoughtForMe;
import com.sladamos.finance.domain.operation.DebtExpense;
import com.sladamos.finance.domain.operation.DebtTerms;
import com.sladamos.finance.domain.operation.Expense;
import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.Income;
import com.sladamos.finance.domain.operation.IncomeOrigin;
import com.sladamos.finance.domain.operation.Lent;
import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.PaidBack;
import com.sladamos.finance.domain.operation.Purchase;
import com.sladamos.finance.domain.operation.Refund;
import com.sladamos.finance.domain.operation.Returned;
import com.sladamos.finance.domain.operation.Transfer;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class OperationPersistenceMapper {

    public Operation toOperation(OperationJpaEntity entity) {
        OperationId id = new OperationId(entity.getId());
        OperationNote note = new OperationNote(entity.getDate(), entity.getTitle(), entity.getDescription());
        return new Operation(id, note, flowOf(entity));
    }

    public void copy(Operation operation, OperationJpaEntity entity) {
        OperationNote note = operation.note();
        entity.setDate(note.date());
        entity.setTitle(note.title());
        entity.setDescription(note.description());
        MoneyFlow flow = operation.flow();
        entity.setType(flow.type());
        entity.setAmount(flow.amount().cents());
        entity.setFromAccountId(flow.from().map(AccountId::value).orElse(null));
        entity.setToAccountId(flow.to().map(AccountId::value).orElse(null));
        entity.setIncomeSource(flow.origin().map(IncomeOrigin::source).orElse(null));
        entity.setIncomePurpose(flow.origin().map(IncomeOrigin::purpose).orElse(null));
        entity.setPerson(flow.terms().map(DebtTerms::person).orElse(null));
        entity.setDueDate(flow.terms().map(DebtTerms::dueDate).orElse(null));
        entity.setDebtId(flow.settledDebt().map(OperationId::value).orElse(null));
        entity.setRefundedId(flow.refundedExpense().map(OperationId::value).orElse(null));
        copyPurchase(flow.purchase(), entity);
    }

    private void copyPurchase(Optional<Purchase> purchase, OperationJpaEntity entity) {
        Set<ExpenseMarker> markers = purchase.map(Purchase::markers).orElse(Set.of());
        List<ExpensePart> parts = purchase.map(Purchase::parts).orElse(List.of());
        List<ExpensePartJpaValue> partValues = parts.stream().map(this::valueOf).toList();
        entity.setShop(purchase.map(Purchase::shop).orElse(null));
        entity.setUnexpected(markers.contains(ExpenseMarker.UNEXPECTED));
        entity.setBig(markers.contains(ExpenseMarker.BIG));
        entity.changeParts(partValues);
    }

    private ExpensePartJpaValue valueOf(ExpensePart part) {
        return new ExpensePartJpaValue(
                part.kindId().value(),
                part.purpose(),
                part.name(),
                part.amount().cents());
    }

    private MoneyFlow flowOf(OperationJpaEntity entity) {
        return switch (entity.getType()) {
            case INCOME -> incomeOf(entity);
            case TRANSFER -> transferOf(entity);
            case EXPENSE -> expenseOf(entity);
            case LENT -> lentOf(entity);
            case BORROWED -> borrowedOf(entity);
            case RETURNED -> returnedOf(entity);
            case PAID_BACK -> paidBackOf(entity);
            case REFUND -> refundOf(entity);
        };
    }

    private Income incomeOf(OperationJpaEntity entity) {
        AccountId account = new AccountId(entity.getToAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        IncomeOrigin origin = new IncomeOrigin(entity.getIncomeSource(), entity.getIncomePurpose());
        return new Income(account, amount, origin);
    }

    private Transfer transferOf(OperationJpaEntity entity) {
        AccountId from = new AccountId(entity.getFromAccountId());
        AccountId to = new AccountId(entity.getToAccountId());
        AccountRoute route = new AccountRoute(from, to);
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        return new Transfer(route, amount);
    }

    private Lent lentOf(OperationJpaEntity entity) {
        AccountId account = new AccountId(entity.getFromAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        DebtTerms terms = new DebtTerms(entity.getPerson(), entity.getDueDate());
        return new Lent(account, amount, terms);
    }

    private MoneyFlow borrowedOf(OperationJpaEntity entity) {
        DebtTerms terms = new DebtTerms(entity.getPerson(), entity.getDueDate());
        if (entity.getToAccountId() == null) {
            List<ExpensePart> parts =
                    entity.getParts().stream().map(this::partOf).toList();
            Purchase bought = new Purchase(entity.getShop(), markersOf(entity), parts);
            return new BoughtForMe(bought, terms);
        }
        AccountId account = new AccountId(entity.getToAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        return new Borrowed(account, amount, terms);
    }

    private Returned returnedOf(OperationJpaEntity entity) {
        AccountId account = new AccountId(entity.getToAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        OperationId debtId = new OperationId(entity.getDebtId());
        return new Returned(account, amount, debtId);
    }

    private PaidBack paidBackOf(OperationJpaEntity entity) {
        AccountId account = new AccountId(entity.getFromAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        OperationId debtId = new OperationId(entity.getDebtId());
        return new PaidBack(account, amount, debtId);
    }

    private MoneyFlow expenseOf(OperationJpaEntity entity) {
        AccountId account = new AccountId(entity.getFromAccountId());
        List<ExpensePart> parts = entity.getParts().stream().map(this::partOf).toList();
        Purchase purchase = new Purchase(entity.getShop(), markersOf(entity), parts);
        if (entity.getDebtId() == null) {
            return new Expense(account, purchase);
        }
        OperationId debtId = new OperationId(entity.getDebtId());
        return new DebtExpense(account, purchase, debtId);
    }

    private Refund refundOf(OperationJpaEntity entity) {
        AccountId account = new AccountId(entity.getToAccountId());
        List<ExpensePart> parts = entity.getParts().stream().map(this::partOf).toList();
        Purchase returnedGoods = new Purchase(entity.getShop(), Set.of(), parts);
        OperationId expenseId = new OperationId(entity.getRefundedId());
        return new Refund(account, returnedGoods, expenseId);
    }

    private Set<ExpenseMarker> markersOf(OperationJpaEntity entity) {
        Set<ExpenseMarker> markers = EnumSet.noneOf(ExpenseMarker.class);
        if (entity.isUnexpected()) {
            markers.add(ExpenseMarker.UNEXPECTED);
        }
        if (entity.isBig()) {
            markers.add(ExpenseMarker.BIG);
        }
        return markers;
    }

    private ExpensePart partOf(ExpensePartJpaValue value) {
        ExpenseKindId kindId = new ExpenseKindId(value.kindId());
        MoneyAmount amount = new MoneyAmount(value.amount());
        return new ExpensePart(kindId, value.purpose(), value.name(), amount);
    }
}
