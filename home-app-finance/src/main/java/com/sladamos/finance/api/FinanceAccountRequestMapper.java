package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PatchAccountRequest;
import com.sladamos.finance.api.request.PutAccountOrderRequest;
import com.sladamos.finance.api.request.PutAccountRequest;
import com.sladamos.finance.api.request.PutDepositEndRequest;
import com.sladamos.finance.application.account.ChangeAccountOrderCommand;
import com.sladamos.finance.application.account.EndDepositCommand;
import com.sladamos.finance.application.account.PatchAccountCommand;
import com.sladamos.finance.application.account.PutAccountCommand;
import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.operation.DepositReturn;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class FinanceAccountRequestMapper {

    public PutAccountCommand putAccountCommand(AccountId id, PutAccountRequest request) {
        FinanceName name = new FinanceName(request.name());
        FinanceIcon icon = new FinanceIcon(request.icon());
        AccountDetails details = new AccountDetails(name, icon, request.type());
        return new PutAccountCommand(id, details);
    }

    public PatchAccountCommand patchAccountCommand(AccountId id, PatchAccountRequest request) {
        FinanceName name = request.name() == null ? null : new FinanceName(request.name());
        FinanceIcon icon = request.icon() == null ? null : new FinanceIcon(request.icon());
        return new PatchAccountCommand(id, name, icon, request.type(), request.archived());
    }

    public ChangeAccountOrderCommand changeAccountOrderCommand(PutAccountOrderRequest request) {
        List<UUID> ids = request.accountIds() == null ? List.of() : request.accountIds();
        List<AccountId> order = ids.stream().map(AccountId::new).toList();
        return new ChangeAccountOrderCommand(order);
    }

    public EndDepositCommand endDepositCommand(AccountId depositId, PutDepositEndRequest request) {
        if (request.returnedAmount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        long interest = request.interest() == null ? 0 : request.interest();
        MoneyAmount returned = new MoneyAmount(request.returnedAmount());
        DepositReturn depositReturn = new DepositReturn(returned, interest);
        OperationNote interestNote = new OperationNote(request.date(), request.interestTitle(), "");
        AccountId targetId = new AccountId(request.toAccountId());
        OperationId transferId = new OperationId(request.transferId());
        OperationId interestId = new OperationId(request.interestId());
        return new EndDepositCommand(depositId, targetId, transferId, interestId, interestNote, depositReturn);
    }
}
