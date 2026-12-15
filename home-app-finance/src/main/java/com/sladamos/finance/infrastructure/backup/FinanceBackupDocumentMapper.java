package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.PurposeShare;
import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.contents.FinancePlans;
import com.sladamos.finance.domain.contents.FinanceSettings;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.AccountDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.AssignmentDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.ExpenseTemplateDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.GoalDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.HighlightedKindsDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.KindDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.MonthlyLimitsDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.OperationDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.RecurringExpenseDocument;
import com.sladamos.finance.infrastructure.backup.FinanceBackupDocument.RecurringIncomeDocument;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class FinanceBackupDocumentMapper {

    private final OperationDocumentMapper operationDocumentMapper;
    private final MonthlyLimitsDocumentMapper monthlyLimitsDocumentMapper;
    private final FinancePlansDocumentMapper financePlansDocumentMapper;

    public FinanceBackupDocumentMapper(
            OperationDocumentMapper operationDocumentMapper,
            MonthlyLimitsDocumentMapper monthlyLimitsDocumentMapper,
            FinancePlansDocumentMapper financePlansDocumentMapper) {
        this.operationDocumentMapper = operationDocumentMapper;
        this.monthlyLimitsDocumentMapper = monthlyLimitsDocumentMapper;
        this.financePlansDocumentMapper = financePlansDocumentMapper;
    }

    public List<AccountDocument> accountDocuments(FinanceContents contents) {
        return contents.accounts().stream().map(this::accountDocument).toList();
    }

    public List<KindDocument> kindDocuments(FinanceContents contents) {
        return contents.kinds().stream().map(this::kindDocument).toList();
    }

    public HighlightedKindsDocument highlightedKindsDocument(FinanceContents contents) {
        HighlightedKinds highlighted = contents.settings().highlightedKinds();
        Set<UUID> kindIds =
                highlighted.kindIds().stream().map(ExpenseKindId::value).collect(Collectors.toSet());
        return new HighlightedKindsDocument(highlighted.mode(), kindIds);
    }

    public List<OperationDocument> operationDocuments(FinanceContents contents) {
        return contents.operations().stream()
                .map(operationDocumentMapper::toDocument)
                .toList();
    }

    public List<AssignmentDocument> assignmentDocuments(FinanceContents contents) {
        return contents.assignments().stream().map(this::assignmentDocument).toList();
    }

    public MonthlyLimitsDocument monthlyLimitsDocument(FinanceContents contents) {
        MonthlyLimits limits = contents.settings().monthlyLimits();
        return monthlyLimitsDocumentMapper.toDocument(limits);
    }

    public List<RecurringExpenseDocument> recurringExpenseDocuments(FinanceContents contents) {
        FinancePlans plans = contents.settings().plans();
        return financePlansDocumentMapper.recurringExpenseDocuments(plans);
    }

    public List<RecurringIncomeDocument> recurringIncomeDocuments(FinanceContents contents) {
        FinancePlans plans = contents.settings().plans();
        return financePlansDocumentMapper.recurringIncomeDocuments(plans);
    }

    public List<GoalDocument> goalDocuments(FinanceContents contents) {
        FinancePlans plans = contents.settings().plans();
        return financePlansDocumentMapper.goalDocuments(plans);
    }

    public List<ExpenseTemplateDocument> expenseTemplateDocuments(FinanceContents contents) {
        FinancePlans plans = contents.settings().plans();
        return financePlansDocumentMapper.expenseTemplateDocuments(plans);
    }

    public FinanceContents toContents(FinanceBackupDocument document) {
        List<Account> accounts =
                document.accounts().stream().map(this::accountOf).toList();
        List<ExpenseKind> kinds = document.kinds().stream().map(this::kindOf).toList();
        HighlightedKinds highlighted = highlightedOf(document.highlightedKinds());
        MonthlyLimits limits = monthlyLimitsDocumentMapper.toLimits(document.monthlyLimits());
        FinancePlans plans = financePlansDocumentMapper.toPlans(document);
        FinanceSettings settings = new FinanceSettings(highlighted, limits, plans);
        List<Operation> operations = document.operations().stream()
                .map(operationDocumentMapper::toOperation)
                .toList();
        List<Assignment> assignments =
                document.assignments().stream().map(this::assignmentOf).toList();
        return new FinanceContents(accounts, kinds, settings, operations, assignments);
    }

    private AssignmentDocument assignmentDocument(Assignment assignment) {
        PurposeShare share = assignment.share();
        return new AssignmentDocument(
                assignment.id().value(),
                assignment.accountId().value(),
                share.purpose(),
                share.amount().cents(),
                assignment.date());
    }

    private Assignment assignmentOf(AssignmentDocument document) {
        AssignmentId id = new AssignmentId(document.id());
        AccountId accountId = new AccountId(document.accountId());
        MoneyAmount amount = new MoneyAmount(document.amount());
        PurposeShare share = new PurposeShare(document.purpose(), amount);
        return new Assignment(id, accountId, share, document.date());
    }

    private AccountDocument accountDocument(Account account) {
        AccountDetails details = account.details();
        return new AccountDocument(
                account.id().value(),
                details.name().value(),
                details.icon().value(),
                details.type(),
                account.archived());
    }

    private KindDocument kindDocument(ExpenseKind kind) {
        ExpenseKindDetails details = kind.details();
        return new KindDocument(
                kind.id().value(), details.name().value(), details.icon().value(), details.purpose(), kind.archived());
    }

    private Account accountOf(AccountDocument document) {
        AccountId id = new AccountId(document.id());
        FinanceName name = new FinanceName(document.name());
        FinanceIcon icon = new FinanceIcon(document.icon());
        AccountDetails details = new AccountDetails(name, icon, document.type());
        return new Account(id, details, document.archived());
    }

    private ExpenseKind kindOf(KindDocument document) {
        ExpenseKindId id = new ExpenseKindId(document.id());
        FinanceName name = new FinanceName(document.name());
        FinanceIcon icon = new FinanceIcon(document.icon());
        ExpenseKindDetails details = new ExpenseKindDetails(name, icon, document.purpose());
        return new ExpenseKind(id, details, document.archived());
    }

    private HighlightedKinds highlightedOf(HighlightedKindsDocument document) {
        Set<ExpenseKindId> kindIds =
                document.kindIds().stream().map(ExpenseKindId::new).collect(Collectors.toSet());
        return new HighlightedKinds(document.mode(), kindIds);
    }
}
