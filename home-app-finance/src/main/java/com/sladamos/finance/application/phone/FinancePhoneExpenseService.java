package com.sladamos.finance.application.phone;

import com.sladamos.finance.domain.phone.PhoneExpense;
import com.sladamos.finance.domain.phone.PhoneExpenseId;
import com.sladamos.finance.domain.phone.PhoneExpenseRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinancePhoneExpenseService {

    private final PhoneExpenseRepository phoneExpenseRepository;

    public FinancePhoneExpenseService(PhoneExpenseRepository phoneExpenseRepository) {
        this.phoneExpenseRepository = phoneExpenseRepository;
    }

    @Transactional(readOnly = true)
    public List<PhoneExpenseView> waiting() {
        return phoneExpenseRepository.waiting().stream().map(this::viewOf).toList();
    }

    public void remove(PhoneExpenseId id) {
        phoneExpenseRepository.remove(id);
    }

    private PhoneExpenseView viewOf(PhoneExpense phoneExpense) {
        return new PhoneExpenseView(phoneExpense.id().value(), phoneExpense.text(), phoneExpense.writtenOn());
    }
}
