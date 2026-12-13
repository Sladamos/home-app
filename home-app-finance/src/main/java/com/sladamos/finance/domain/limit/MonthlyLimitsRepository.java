package com.sladamos.finance.domain.limit;

public interface MonthlyLimitsRepository {

    MonthlyLimits current();

    void save(MonthlyLimits monthlyLimits);
}
