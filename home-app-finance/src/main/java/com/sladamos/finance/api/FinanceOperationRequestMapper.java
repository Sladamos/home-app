package com.sladamos.finance.api;

import com.sladamos.finance.api.request.ExpensePartRequest;
import com.sladamos.finance.api.request.MoneyFlowRequest;
import com.sladamos.finance.api.request.PatchOperationRequest;
import com.sladamos.finance.api.request.PutOperationRequest;
import com.sladamos.finance.application.operation.PatchOperationCommand;
import com.sladamos.finance.application.operation.PutOperationCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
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
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class FinanceOperationRequestMapper {

    public PutOperationCommand putOperationCommand(OperationId id, PutOperationRequest request) {
        OperationNote note = new OperationNote(request.date(), request.title(), request.description());
        MoneyFlow flow = flowOf(request.flow());
        Operation operation = new Operation(id, note, flow);
        return new PutOperationCommand(operation);
    }

    public PatchOperationCommand patchOperationCommand(OperationId id, PatchOperationRequest request) {
        MoneyFlow flow = request.flow() == null ? null : flowOf(request.flow());
        return new PatchOperationCommand(id, request.date(), request.title(), request.description(), flow);
    }

    private MoneyFlow flowOf(MoneyFlowRequest request) {
        if (request == null || request.type() == null) {
            throw new InvalidFinanceValueException("finance.validation.flow");
        }
        return switch (request.type()) {
            case INCOME -> incomeOf(request);
            case TRANSFER -> transferOf(request);
            case EXPENSE -> expenseOf(request);
        };
    }

    private Income incomeOf(MoneyFlowRequest request) {
        AccountId account = new AccountId(request.toAccountId());
        MoneyAmount amount = amountOf(request.amount());
        IncomeOrigin origin = new IncomeOrigin(request.source(), request.purpose());
        return new Income(account, amount, origin);
    }

    private Transfer transferOf(MoneyFlowRequest request) {
        AccountId from = new AccountId(request.fromAccountId());
        AccountId to = new AccountId(request.toAccountId());
        AccountRoute route = new AccountRoute(from, to);
        MoneyAmount amount = amountOf(request.amount());
        return new Transfer(route, amount);
    }

    private Expense expenseOf(MoneyFlowRequest request) {
        AccountId account = new AccountId(request.fromAccountId());
        List<ExpensePartRequest> sentParts = request.parts() == null ? List.of() : request.parts();
        List<ExpensePart> parts = sentParts.stream().map(this::partOf).toList();
        Set<ExpenseMarker> markers = request.markers() == null ? Set.of() : Set.copyOf(request.markers());
        Purchase purchase = new Purchase(request.shop(), markers, parts);
        if (request.amount() != null && request.amount() != purchase.total().cents()) {
            throw new FinanceRuleViolationException("finance.operation.partsSum");
        }
        return new Expense(account, purchase);
    }

    private ExpensePart partOf(ExpensePartRequest request) {
        ExpenseKindId kindId = new ExpenseKindId(request.kindId());
        MoneyAmount amount = amountOf(request.amount());
        return new ExpensePart(kindId, request.purpose(), request.name(), amount);
    }

    private MoneyAmount amountOf(Long cents) {
        if (cents == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        return new MoneyAmount(cents);
    }
}
