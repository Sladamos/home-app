package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutAssignmentRequest;
import com.sladamos.finance.application.assignment.PutAssignmentCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.PurposeShare;
import org.springframework.stereotype.Component;

@Component
public class FinanceAssignmentRequestMapper {

    public PutAssignmentCommand putAssignmentCommand(AssignmentId id, PutAssignmentRequest request) {
        AccountId accountId = new AccountId(request.accountId());
        MoneyAmount amount = request.amount() == null ? null : new MoneyAmount(request.amount());
        PurposeShare share = new PurposeShare(request.purpose(), amount);
        Assignment assignment = new Assignment(id, accountId, share, request.date());
        return new PutAssignmentCommand(assignment);
    }
}
