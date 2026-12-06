package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.statistics.ReadingPace;
import java.util.List;

public record ReadingStatisticsView(
        Integer year,
        ReadingPace pace,
        List<Integer> years,
        ReadingTotals totals,
        ReadingTotals previousYear,
        List<ReadingTimelinePoint> timeline,
        List<GenreCount> genres,
        RatingSummary ratings,
        List<AuthorCount> authors,
        List<ReadBookView> highlights,
        List<ReadBookView> recent,
        YearAwardsView awards,
        ChallengeView challenge,
        StreakView streak) {}
