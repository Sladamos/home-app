package com.sladamos.finance.domain.account;

import java.util.List;
import java.util.Optional;

public interface AccountRepository {

    List<Account> all();

    Optional<Account> findById(AccountId id);

    Account get(AccountId id);

    void save(Account account);

    void saveOrder(List<AccountId> order);

    void remove(AccountId id);
}
