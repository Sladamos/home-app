package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.domain.account.AccountType;
import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.kind.HighlightMode;
import com.sladamos.finance.domain.operation.ExpenseMarker;
import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.OperationType;
import com.sladamos.finance.domain.recurring.IncomeStepType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record FinanceBackupDocument(
        int formatVersion,
        Instant createdAt,
        List<AccountDocument> accounts,
        List<KindDocument> kinds,
        HighlightedKindsDocument highlightedKinds,
        List<OperationDocument> operations,
        List<AssignmentDocument> assignments,
        MonthlyLimitsDocument monthlyLimits,
        List<RecurringExpenseDocument> recurringExpenses,
        List<GoalDocument> goals,
        List<ExpenseTemplateDocument> expenseTemplates,
        List<RecurringIncomeDocument> recurringIncomes) {

    public FinanceBackupDocument {
        assignments = assignments == null ? List.of() : assignments;
        recurringExpenses = recurringExpenses == null ? List.of() : recurringExpenses;
        goals = goals == null ? List.of() : goals;
        expenseTemplates = expenseTemplates == null ? List.of() : expenseTemplates;
        recurringIncomes = recurringIncomes == null ? List.of() : recurringIncomes;
        monthlyLimits = monthlyLimits == null ? new MonthlyLimitsDocument(null, null) : monthlyLimits;
    }

    public record AccountDocument(UUID id, String name, String icon, AccountType type, boolean archived) {}

    public record KindDocument(UUID id, String name, String icon, ExpensePurpose purpose, boolean archived) {}

    public record HighlightedKindsDocument(HighlightMode mode, Set<UUID> kindIds) {

        public HighlightedKindsDocument {
            kindIds = kindIds == null ? Set.of() : kindIds;
        }
    }

    public record OperationDocument(
            UUID id, LocalDate date, String title, String description, MoneyFlowDocument flow) {}

    public record MonthlyLimitsDocument(Long want, List<KindLimitDocument> kinds) {

        public MonthlyLimitsDocument {
            kinds = kinds == null ? List.of() : kinds;
        }
    }

    public record RecurringExpenseDocument(
            UUID id,
            String title,
            long amount,
            UUID accountId,
            UUID kindId,
            ExpensePurpose purpose,
            LocalDate startDate,
            int dayOfMonth,
            LocalDate nextDate) {}

    public record RecurringIncomeDocument(
            UUID id,
            String title,
            long amount,
            UUID accountId,
            IncomeSource source,
            LocalDate startDate,
            int dayOfMonth,
            LocalDate nextDate,
            List<IncomeStepDocument> steps) {

        public RecurringIncomeDocument {
            steps = steps == null ? List.of() : steps;
        }
    }

    public record IncomeStepDocument(IncomeStepType type, long amount, UUID accountId, ExpensePurpose purpose) {}

    public record ExpenseTemplateDocument(
            UUID id, String title, String shop, long amount, UUID accountId, UUID kindId, ExpensePurpose purpose) {}

    public record GoalDocument(
            UUID id,
            String name,
            long target,
            LocalDate startDate,
            LocalDate deadline,
            List<GoalEntryDocument> entries) {

        public GoalDocument {
            entries = entries == null ? List.of() : entries;
        }
    }

    public record GoalEntryDocument(UUID id, long amount, LocalDate date) {}

    public record KindLimitDocument(UUID kindId, long amount) {}

    public record AssignmentDocument(UUID id, UUID accountId, ExpensePurpose purpose, long amount, LocalDate date) {}

    public record MoneyFlowDocument(
            OperationType type,
            long amount,
            UUID fromAccountId,
            UUID toAccountId,
            IncomeSource source,
            IncomePurpose purpose,
            String shop,
            Set<ExpenseMarker> markers,
            List<ExpensePartDocument> parts,
            String person,
            LocalDate dueDate,
            UUID debtId,
            UUID expenseId) {

        public MoneyFlowDocument {
            parts = parts == null ? List.of() : parts;
        }
    }

    public record ExpensePartDocument(UUID kindId, ExpensePurpose purpose, String name, long amount) {}
}
