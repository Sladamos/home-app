package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.statistics.ReadingPace;
import java.util.List;

public record ReadingTimeSettingsView(ReadingPace pace, List<GenreReadingFactorView> genres) {}
