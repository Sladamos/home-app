package com.sladamos.finance.api.request;

import java.time.LocalDate;

public interface RecurringPlanRequest {

    LocalDate startDate();

    Integer dayOfMonth();

    LocalDate resumedFrom();
}
