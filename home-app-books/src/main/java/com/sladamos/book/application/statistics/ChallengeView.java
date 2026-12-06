package com.sladamos.book.application.statistics;

import java.util.List;

public record ChallengeView(
        int year,
        Integer goalBooks,
        Integer goalPages,
        int books,
        int pages,
        int plannedBooks,
        int forecastBooks,
        boolean running,
        List<PastChallengeView> past) {}
