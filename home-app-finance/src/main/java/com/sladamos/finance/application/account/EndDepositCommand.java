package com.sladamos.finance.application.account;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.operation.DepositReturn;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationNote;

public record EndDepositCommand(
        AccountId depositId,
        AccountId targetId,
        OperationId transferId,
        OperationId interestId,
        OperationNote interestNote,
        DepositReturn depositReturn) {}
