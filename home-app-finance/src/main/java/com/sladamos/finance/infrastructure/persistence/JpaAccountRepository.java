package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.account.Account;
import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountRepository;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAccountRepository implements AccountRepository {

    private final AccountJpaEntityRepository accountJpaEntityRepository;

    public JpaAccountRepository(AccountJpaEntityRepository accountJpaEntityRepository) {
        this.accountJpaEntityRepository = accountJpaEntityRepository;
    }

    @Override
    public List<Account> all() {
        return accountJpaEntityRepository.findAllByOrderByPlace().stream()
                .map(this::toAccount)
                .toList();
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return accountJpaEntityRepository.findById(id.value()).map(this::toAccount);
    }

    @Override
    public Account get(AccountId id) {
        return findById(id).orElseThrow(() -> new FinanceNotFoundException("finance.account.notFound"));
    }

    @Override
    public void save(Account account) {
        UUID id = account.id().value();
        AccountJpaEntity entity = accountJpaEntityRepository.findById(id).orElseGet(() -> newEntity(id));
        AccountDetails details = account.details();
        entity.setName(details.name().value());
        entity.setNameKey(details.name().key());
        entity.setIcon(details.icon().value());
        entity.setType(details.type());
        entity.setArchived(account.archived());
        accountJpaEntityRepository.save(entity);
    }

    @Override
    public void saveOrder(List<AccountId> order) {
        List<AccountJpaEntity> entities = accountJpaEntityRepository.findAll();
        entities.forEach(entity -> entity.setPlace(order.indexOf(new AccountId(entity.getId()))));
        accountJpaEntityRepository.saveAll(entities);
    }

    @Override
    public void remove(AccountId id) {
        accountJpaEntityRepository.deleteById(id.value());
    }

    private AccountJpaEntity newEntity(UUID id) {
        int place = accountJpaEntityRepository
                .findFirstByOrderByPlaceDesc()
                .map(last -> last.getPlace() + 1)
                .orElse(0);
        return new AccountJpaEntity(id, place);
    }

    private Account toAccount(AccountJpaEntity entity) {
        AccountId id = new AccountId(entity.getId());
        FinanceName name = new FinanceName(entity.getName());
        FinanceIcon icon = new FinanceIcon(entity.getIcon());
        AccountDetails details = new AccountDetails(name, icon, entity.getType());
        return new Account(id, details, entity.isArchived());
    }
}
