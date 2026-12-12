package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.account.Account;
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
            "UPDATE finance.operation SET debt_id = NULL",
            "DELETE FROM finance.operation",
            "DELETE FROM finance.expense_kind",
            "DELETE FROM finance.account");

    private final EntityManager entityManager;
    private final AccountPersistenceMapper accountPersistenceMapper;
    private final ExpenseKindPersistenceMapper expenseKindPersistenceMapper;
    private final OperationPersistenceMapper operationPersistenceMapper;

    public FinanceTables(
            EntityManager entityManager,
            AccountPersistenceMapper accountPersistenceMapper,
            ExpenseKindPersistenceMapper expenseKindPersistenceMapper,
            OperationPersistenceMapper operationPersistenceMapper) {
        this.entityManager = entityManager;
        this.accountPersistenceMapper = accountPersistenceMapper;
        this.expenseKindPersistenceMapper = expenseKindPersistenceMapper;
        this.operationPersistenceMapper = operationPersistenceMapper;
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
        oldestFirst.forEach(this::persistWithoutDebt);
        entityManager.flush();
        oldestFirst.forEach(this::linkWithDebt);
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

    private void persistWithoutDebt(Operation operation) {
        OperationJpaEntity entity = new OperationJpaEntity(operation.id().value());
        operationPersistenceMapper.copy(operation, entity);
        entity.setDebtId(null);
        entityManager.persist(entity);
    }

    private void linkWithDebt(Operation operation) {
        OperationJpaEntity entity =
                entityManager.find(OperationJpaEntity.class, operation.id().value());
        operation.flow().settledDebt().map(OperationId::value).ifPresent(entity::setDebtId);
    }
}
