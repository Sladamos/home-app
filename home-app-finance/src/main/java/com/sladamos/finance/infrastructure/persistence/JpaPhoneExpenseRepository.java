package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.phone.PhoneExpense;
import com.sladamos.finance.domain.phone.PhoneExpenseId;
import com.sladamos.finance.domain.phone.PhoneExpenseRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPhoneExpenseRepository implements PhoneExpenseRepository {

    private final PhoneExpenseJpaEntityRepository phoneExpenseJpaEntityRepository;

    public JpaPhoneExpenseRepository(PhoneExpenseJpaEntityRepository phoneExpenseJpaEntityRepository) {
        this.phoneExpenseJpaEntityRepository = phoneExpenseJpaEntityRepository;
    }

    @Override
    public List<PhoneExpense> waiting() {
        return phoneExpenseJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(this::phoneExpenseOf)
                .toList();
    }

    @Override
    public void remove(PhoneExpenseId id) {
        phoneExpenseJpaEntityRepository.deleteById(id.value());
    }

    private PhoneExpense phoneExpenseOf(PhoneExpenseJpaEntity entity) {
        PhoneExpenseId id = new PhoneExpenseId(entity.getId());
        return new PhoneExpense(id, entity.getWrittenText(), entity.getWrittenOn());
    }
}
