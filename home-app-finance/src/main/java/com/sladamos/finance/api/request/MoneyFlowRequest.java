package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.OperationType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "FinanceMoneyFlowRequest",
        description = "Amounts are in grosze; the amount of an expense is the sum of its parts")
public record MoneyFlowRequest(
        OperationType type,
        Long amount,
        UUID fromAccountId,
        UUID toAccountId,
        IncomeSource source,
        IncomePurpose purpose,
        String shop,
        List<ExpenseMarker> markers,
        List<ExpensePartRequest> parts,
        String person,
        LocalDate dueDate,
        UUID debtId,
        UUID expenseId) {}
