package com.sladamos.book.application.statistics;

import java.util.List;

public record YearAwardsView(int year, List<MonthAwardsView> months, AwardView bookOfYear, boolean tie) {}
