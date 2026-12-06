package com.sladamos.book.application.statistics;

import java.util.List;

public record MonthAwardsView(int month, List<ReadBookView> books, AwardView award, boolean tie, boolean ended) {}
