package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import org.springframework.stereotype.Component;

@Component
public class ExpenseKindPersistenceMapper {

    public ExpenseKind toKind(ExpenseKindJpaEntity entity) {
        ExpenseKindId id = new ExpenseKindId(entity.getId());
        FinanceName name = new FinanceName(entity.getName());
        FinanceIcon icon = new FinanceIcon(entity.getIcon());
        ExpenseKindDetails details = new ExpenseKindDetails(name, icon, entity.getPurpose());
        return new ExpenseKind(id, details, entity.isArchived());
    }

    public void copy(ExpenseKind kind, ExpenseKindJpaEntity entity) {
        ExpenseKindDetails details = kind.details();
        entity.setName(details.name().value());
        entity.setNameKey(details.name().key());
        entity.setIcon(details.icon().value());
        entity.setPurpose(details.purpose());
        entity.setArchived(kind.archived());
    }
}
