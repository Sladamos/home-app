package com.sladamos.finance.infrastructure.backup;

import com.sladamos.finance.application.backup.FinanceBackup;
import com.sladamos.finance.application.backup.FinanceBackupFormat;
import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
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
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class JsonFinanceBackupFormat implements FinanceBackupFormat {

    private static final int FORMAT_VERSION = 1;

    private static final String UNREADABLE = "finance.backup.format";

    private final ObjectMapper objectMapper;
    private final FinanceBackupDocumentMapper financeBackupDocumentMapper;

    public JsonFinanceBackupFormat(ObjectMapper objectMapper, FinanceBackupDocumentMapper financeBackupDocumentMapper) {
        this.objectMapper = objectMapper;
        this.financeBackupDocumentMapper = financeBackupDocumentMapper;
    }

    @Override
    public byte[] write(FinanceBackup backup) {
        FinanceContents contents = backup.contents();
        List<AccountDocument> accounts = financeBackupDocumentMapper.accountDocuments(contents);
        List<KindDocument> kinds = financeBackupDocumentMapper.kindDocuments(contents);
        HighlightedKindsDocument highlightedKinds = financeBackupDocumentMapper.highlightedKindsDocument(contents);
        List<OperationDocument> operations = financeBackupDocumentMapper.operationDocuments(contents);
        List<AssignmentDocument> assignments = financeBackupDocumentMapper.assignmentDocuments(contents);
        MonthlyLimitsDocument monthlyLimits = financeBackupDocumentMapper.monthlyLimitsDocument(contents);
        List<RecurringExpenseDocument> recurringExpenses =
                financeBackupDocumentMapper.recurringExpenseDocuments(contents);
        List<RecurringIncomeDocument> recurringIncomes = financeBackupDocumentMapper.recurringIncomeDocuments(contents);
        List<GoalDocument> goals = financeBackupDocumentMapper.goalDocuments(contents);
        List<ExpenseTemplateDocument> expenseTemplates = financeBackupDocumentMapper.expenseTemplateDocuments(contents);
        FinanceBackupDocument document = new FinanceBackupDocument(
                FORMAT_VERSION,
                backup.createdAt(),
                accounts,
                kinds,
                highlightedKinds,
                operations,
                assignments,
                monthlyLimits,
                recurringExpenses,
                goals,
                expenseTemplates,
                recurringIncomes);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(document);
    }

    @Override
    public FinanceBackup read(byte[] file) {
        try {
            FinanceBackupDocument document = objectMapper.readValue(file, FinanceBackupDocument.class);
            return Optional.ofNullable(document)
                    .filter(this::isComplete)
                    .map(this::backupOf)
                    .orElseThrow(() -> new FinanceRuleViolationException(UNREADABLE));
        } catch (JacksonException | InvalidFinanceValueException | FinanceRuleViolationException exception) {
            throw new FinanceRuleViolationException(UNREADABLE);
        }
    }

    private boolean isComplete(FinanceBackupDocument document) {
        return document.formatVersion() == FORMAT_VERSION
                && document.createdAt() != null
                && document.accounts() != null
                && document.kinds() != null
                && document.highlightedKinds() != null
                && document.operations() != null;
    }

    private FinanceBackup backupOf(FinanceBackupDocument document) {
        FinanceContents contents = financeBackupDocumentMapper.toContents(document);
        return new FinanceBackup(document.createdAt(), contents);
    }
}
