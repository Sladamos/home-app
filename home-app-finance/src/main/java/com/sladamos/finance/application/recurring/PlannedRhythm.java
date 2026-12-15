package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import java.time.LocalDate;

public record PlannedRhythm(MonthlyRhythm rhythm, LocalDate resumedFrom) {}
