package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.OperationType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "FinanceMoneyFlowView",
        description = "Amounts are in grosze",
        requiredProperties = {"type", "amount", "markers", "parts"})
public record MoneyFlowView(
        OperationType type,
        long amount,
        UUID fromAccountId,
        UUID toAccountId,
        IncomeSource source,
        IncomePurpose purpose,
        String shop,
        List<ExpenseMarker> markers,
        List<ExpensePartView> parts,
        String person,
        LocalDate dueDate,
        UUID debtId,
        UUID expenseId) {}
