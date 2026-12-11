package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;
import org.springframework.stereotype.Component;

@Component
public class AccountPersistenceMapper {

    public Account toAccount(AccountJpaEntity entity) {
        AccountId id = new AccountId(entity.getId());
        FinanceName name = new FinanceName(entity.getName());
        FinanceIcon icon = new FinanceIcon(entity.getIcon());
        AccountDetails details = new AccountDetails(name, icon, entity.getType());
        return new Account(id, details, entity.isArchived());
    }

    public void copy(Account account, AccountJpaEntity entity) {
        AccountDetails details = account.details();
        entity.setName(details.name().value());
        entity.setNameKey(details.name().key());
        entity.setIcon(details.icon().value());
        entity.setType(details.type());
        entity.setArchived(account.archived());
    }
}
