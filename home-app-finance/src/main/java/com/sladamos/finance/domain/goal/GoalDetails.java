package com.sladamos.finance.domain.goal;

import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;

public record GoalDetails(FinanceName name, MoneyAmount target, GoalPeriod period) {}
