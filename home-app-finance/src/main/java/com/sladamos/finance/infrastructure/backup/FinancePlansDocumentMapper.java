package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.contents.FinancePlans;
import com.sladamos.finance.domain.goal.Goal;
import com.sladamos.finance.domain.goal.GoalDetails;
import com.sladamos.finance.domain.goal.GoalEntry;
import com.sladamos.finance.domain.goal.GoalEntryId;
import com.sladamos.finance.domain.goal.GoalId;
import com.sladamos.finance.domain.goal.GoalPeriod;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.recurring.IncomeStep;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import com.sladamos.finance.domain.template.ExpenseTemplate;
import com.sladamos.finance.domain.template.ExpenseTemplateDetails;
import com.sladamos.finance.domain.template.ExpenseTemplateId;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.ExpenseTemplateDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.GoalDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.GoalEntryDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.IncomeStepDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.RecurringExpenseDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.RecurringIncomeDocument;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class FinancePlansDocumentMapper {

    public List<RecurringExpenseDocument> recurringExpenseDocuments(FinancePlans plans) {
        return plans.recurringExpenses().stream()
                .map(this::recurringExpenseDocument)
                .toList();
    }

    public List<RecurringIncomeDocument> recurringIncomeDocuments(FinancePlans plans) {
        return plans.recurringIncomes().stream()
                .map(this::recurringIncomeDocument)
                .toList();
    }

    public List<GoalDocument> goalDocuments(FinancePlans plans) {
        return plans.goals().stream().map(this::goalDocument).toList();
    }

    public List<ExpenseTemplateDocument> expenseTemplateDocuments(FinancePlans plans) {
        return plans.expenseTemplates().stream()
                .map(this::expenseTemplateDocument)
                .toList();
    }

    public FinancePlans toPlans(FinanceBackupDocument document) {
        List<RecurringExpense> recurringExpenses = document.recurringExpenses().stream()
                .map(this::recurringExpenseOf)
                .toList();
        List<RecurringIncome> recurringIncomes = document.recurringIncomes().stream()
                .map(this::recurringIncomeOf)
                .toList();
        List<Goal> goals = document.goals().stream().map(this::goalOf).toList();
        List<ExpenseTemplate> expenseTemplates = document.expenseTemplates().stream()
                .map(this::expenseTemplateOf)
                .toList();
        return new FinancePlans(recurringExpenses, recurringIncomes, goals, expenseTemplates);
    }

    private RecurringExpenseDocument recurringExpenseDocument(RecurringExpense recurringExpense) {
        RecurringExpenseDetails details = recurringExpense.details();
        ExpensePart part = details.part();
        MonthlySchedule schedule = recurringExpense.schedule();
        return new RecurringExpenseDocument(
                recurringExpense.id().value(),
                details.title(),
                part.amount().cents(),
                details.accountId().value(),
                part.kindId().value(),
                part.purpose(),
                schedule.rhythm().startDate(),
                schedule.rhythm().dayOfMonth(),
                schedule.nextDate());
    }

    private RecurringExpense recurringExpenseOf(RecurringExpenseDocument document) {
        RecurringExpenseId id = new RecurringExpenseId(document.id());
        AccountId accountId = new AccountId(document.accountId());
        ExpenseKindId kindId = new ExpenseKindId(document.kindId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        ExpensePart part = new ExpensePart(kindId, document.purpose(), "", amount);
        RecurringExpenseDetails details = new RecurringExpenseDetails(document.title(), accountId, part);
        MonthlyRhythm rhythm = new MonthlyRhythm(document.startDate(), document.dayOfMonth());
        MonthlySchedule schedule = new MonthlySchedule(rhythm, document.nextDate());
        return new RecurringExpense(id, details, schedule);
    }

    private RecurringIncomeDocument recurringIncomeDocument(RecurringIncome recurringIncome) {
        RecurringIncomeDetails details = recurringIncome.details();
        MonthlySchedule schedule = recurringIncome.schedule();
        return new RecurringIncomeDocument(
                recurringIncome.id().value(),
                details.title(),
                details.amount().cents(),
                details.accountId().value(),
                details.source(),
                schedule.rhythm().startDate(),
                schedule.rhythm().dayOfMonth(),
                schedule.nextDate(),
                details.steps().stream().map(this::incomeStepDocument).toList());
    }

    private IncomeStepDocument incomeStepDocument(IncomeStep step) {
        UUID accountId = step.isTransfer() ? step.accountId().value() : null;
        return new IncomeStepDocument(step.type(), step.amount().cents(), accountId, step.purpose());
    }

    private IncomeStep incomeStepOf(IncomeStepDocument document) {
        AccountId accountId = document.accountId() == null ? null : new AccountId(document.accountId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        return new IncomeStep(document.type(), amount, accountId, document.purpose());
    }

    private RecurringIncome recurringIncomeOf(RecurringIncomeDocument document) {
        RecurringIncomeId id = new RecurringIncomeId(document.id());
        AccountId accountId = new AccountId(document.accountId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        List<IncomeStep> steps =
                document.steps().stream().map(this::incomeStepOf).toList();
        RecurringIncomeDetails details =
                new RecurringIncomeDetails(document.title(), accountId, amount, document.source(), steps);
        MonthlyRhythm rhythm = new MonthlyRhythm(document.startDate(), document.dayOfMonth());
        MonthlySchedule schedule = new MonthlySchedule(rhythm, document.nextDate());
        return new RecurringIncome(id, details, schedule);
    }

    private ExpenseTemplateDocument expenseTemplateDocument(ExpenseTemplate template) {
        ExpenseTemplateDetails details = template.details();
        ExpensePart part = details.part();
        return new ExpenseTemplateDocument(
                template.id().value(),
                details.title(),
                details.shop(),
                part.amount().cents(),
                details.accountId().value(),
                part.kindId().value(),
                part.purpose());
    }

    private ExpenseTemplate expenseTemplateOf(ExpenseTemplateDocument document) {
        ExpenseTemplateId id = new ExpenseTemplateId(document.id());
        AccountId accountId = new AccountId(document.accountId());
        ExpenseKindId kindId = new ExpenseKindId(document.kindId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        ExpensePart part = new ExpensePart(kindId, document.purpose(), "", amount);
        ExpenseTemplateDetails details = new ExpenseTemplateDetails(document.title(), document.shop(), accountId, part);
        return new ExpenseTemplate(id, details);
    }

    private GoalDocument goalDocument(Goal goal) {
        GoalDetails details = goal.details();
        GoalPeriod period = details.period();
        List<GoalEntryDocument> entries =
                goal.entries().stream().map(this::entryDocument).toList();
        return new GoalDocument(
                goal.id().value(),
                details.name().value(),
                details.target().cents(),
                period.start(),
                period.deadline(),
                entries);
    }

    private GoalEntryDocument entryDocument(GoalEntry entry) {
        return new GoalEntryDocument(entry.id().value(), entry.amount().cents(), entry.date());
    }

    private Goal goalOf(GoalDocument document) {
        GoalId id = new GoalId(document.id());
        FinanceName name = new FinanceName(document.name());
        MoneyAmount target = new MoneyAmount(document.target());
        GoalPeriod period = new GoalPeriod(document.startDate(), document.deadline());
        GoalDetails details = new GoalDetails(name, target, period);
        List<GoalEntry> entries = document.entries().stream().map(this::entryOf).toList();
        return new Goal(id, details, entries);
    }

    private GoalEntry entryOf(GoalEntryDocument document) {
        GoalEntryId id = new GoalEntryId(document.id());
        MoneyAmount amount = new MoneyAmount(document.amount());
        return new GoalEntry(id, amount, document.date());
    }
}
