package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.contents.FinanceContents;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Session;
import org.springframework.stereotype.Component;

@Component
public class FinanceTables {

    private static final int ROWS_SENT_TOGETHER = 100;

    private static final List<String> STATEMENTS_CLEARING_TABLES = List.of(
            "DELETE FROM finance.highlighted_kind",
            "DELETE FROM finance.expense_part",
            "UPDATE finance.operation SET debt_id = NULL, refunded_id = NULL",
            "DELETE FROM finance.operation",
            "DELETE FROM finance.assignment",
            "DELETE FROM finance.kind_limit",
            "DELETE FROM finance.recurring_expense",
            "DELETE FROM finance.recurring_income_step",
            "DELETE FROM finance.recurring_income",
            "DELETE FROM finance.expense_template",
            "DELETE FROM finance.goal_entry",
            "DELETE FROM finance.goal",
            "DELETE FROM finance.expense_kind",
            "DELETE FROM finance.account");

    private final EntityManager entityManager;
    private final AccountPersistenceMapper accountPersistenceMapper;
    private final ExpenseKindPersistenceMapper expenseKindPersistenceMapper;
    private final OperationPersistenceMapper operationPersistenceMapper;
    private final AssignmentPersistenceMapper assignmentPersistenceMapper;

    public FinanceTables(
            EntityManager entityManager,
            AccountPersistenceMapper accountPersistenceMapper,
            ExpenseKindPersistenceMapper expenseKindPersistenceMapper,
            OperationPersistenceMapper operationPersistenceMapper,
            AssignmentPersistenceMapper assignmentPersistenceMapper) {
        this.entityManager = entityManager;
        this.accountPersistenceMapper = accountPersistenceMapper;
        this.expenseKindPersistenceMapper = expenseKindPersistenceMapper;
        this.operationPersistenceMapper = operationPersistenceMapper;
        this.assignmentPersistenceMapper = assignmentPersistenceMapper;
    }

    public void clear() {
        entityManager.flush();
        STATEMENTS_CLEARING_TABLES.forEach(
                statement -> entityManager.createNativeQuery(statement).executeUpdate());
        entityManager.clear();
    }

    public void fill(FinanceContents contents) {
        Session session = entityManager.unwrap(Session.class);
        session.setJdbcBatchSize(ROWS_SENT_TOGETHER);
        persistAccounts(contents.accounts());
        persistKinds(contents.kinds());
        entityManager.flush();
        List<Operation> oldestFirst = contents.operations().reversed();
        oldestFirst.forEach(this::persistWithoutLinks);
        entityManager.flush();
        oldestFirst.forEach(this::link);
        contents.assignments().reversed().forEach(this::persistAssignment);
        entityManager.flush();
        entityManager.clear();
    }

    private void persistAccounts(List<Account> accounts) {
        for (int place = 0; place < accounts.size(); place++) {
            Account account = accounts.get(place);
            AccountJpaEntity entity = new AccountJpaEntity(account.id().value(), place);
            accountPersistenceMapper.copy(account, entity);
            entityManager.persist(entity);
        }
    }

    private void persistKinds(List<ExpenseKind> kinds) {
        for (int place = 0; place < kinds.size(); place++) {
            ExpenseKind kind = kinds.get(place);
            ExpenseKindJpaEntity entity = new ExpenseKindJpaEntity(kind.id().value(), place);
            expenseKindPersistenceMapper.copy(kind, entity);
            entityManager.persist(entity);
        }
    }

    private void persistWithoutLinks(Operation operation) {
        OperationJpaEntity entity = new OperationJpaEntity(operation.id().value());
        operationPersistenceMapper.copy(operation, entity);
        entity.setDebtId(null);
        entity.setRefundedId(null);
        entityManager.persist(entity);
    }

    private void persistAssignment(Assignment assignment) {
        AssignmentJpaEntity entity = new AssignmentJpaEntity(assignment.id().value());
        assignmentPersistenceMapper.copy(assignment, entity);
        entityManager.persist(entity);
    }

    private void link(Operation operation) {
        OperationJpaEntity entity =
                entityManager.find(OperationJpaEntity.class, operation.id().value());
        operation.flow().settledDebt().map(OperationId::value).ifPresent(entity::setDebtId);
        operation.flow().refundedExpense().map(OperationId::value).ifPresent(entity::setRefundedId);
    }
}
