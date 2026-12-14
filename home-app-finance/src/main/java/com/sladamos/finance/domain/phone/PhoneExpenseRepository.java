package com.sladamos.finance.domain.phone;

import java.util.List;

public interface PhoneExpenseRepository {

    List<PhoneExpense> waiting();

    void remove(PhoneExpenseId id);
}
