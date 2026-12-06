package com.sladamos.book.application.statistics;

import java.util.List;

public record ReadingStatisticsView(
        Integer year,
        List<Integer> years,
        ReadingTotals totals,
        ReadingTotals previousYear,
        List<ReadingTimelinePoint> timeline,
        List<GenreCount> genres,
        RatingSummary ratings,
        List<AuthorCount> authors,
        List<ReadBookView> highlights,
        YearAwardsView awards,
        ChallengeView challenge,
        StreakView streak) {}
