package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.account.Account;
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
    private final AccountPersistenceMapper accountPersistenceMapper;

    public JpaAccountRepository(
            AccountJpaEntityRepository accountJpaEntityRepository, AccountPersistenceMapper accountPersistenceMapper) {
        this.accountJpaEntityRepository = accountJpaEntityRepository;
        this.accountPersistenceMapper = accountPersistenceMapper;
    }

    @Override
    public List<Account> all() {
        return accountJpaEntityRepository.findAllByOrderByPlace().stream()
                .map(accountPersistenceMapper::toAccount)
                .toList();
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return accountJpaEntityRepository.findById(id.value()).map(accountPersistenceMapper::toAccount);
    }

    @Override
    public Account get(AccountId id) {
        return findById(id).orElseThrow(() -> new FinanceNotFoundException("finance.account.notFound"));
    }

    @Override
    public void save(Account account) {
        UUID id = account.id().value();
        AccountJpaEntity entity = accountJpaEntityRepository.findById(id).orElseGet(() -> newEntity(id));
        accountPersistenceMapper.copy(account, entity);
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
}
